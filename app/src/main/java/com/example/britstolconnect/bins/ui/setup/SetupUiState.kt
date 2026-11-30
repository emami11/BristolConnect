package com.example.britstolconnect.bins.ui.setup

import java.time.LocalTime
import com.example.britstolconnect.bins.data.HomeLocation
import com.example.britstolconnect.bins.data.HouseholdSchedule
import com.example.britstolconnect.bins.data.PostcodeLookupResult
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Where the postcode check has got to. */
sealed interface PostcodeStatus {
    data object NotChecked : PostcodeStatus
    data object Checking : PostcodeStatus
    data class Valid(val location: HomeLocation) : PostcodeStatus
    data class Invalid(val message: String) : PostcodeStatus
}

/** The answers the resident has given so far on the setup screen. null = not answered yet. */
data class SetupUiState(
    val postcodeInput: String = "",
    val postcodeStatus: PostcodeStatus = PostcodeStatus.NotChecked,
    val collectionDay: DayOfWeek? = null,
    val blackBinThisWeek: Boolean? = null,
    val hasGardenWaste: Boolean = false,
    val greenBinThisWeek: Boolean? = null,
    val remindersEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(19, 0),
    val showNotificationPermissionHint: Boolean = false,
    val isSaving: Boolean = false
) {
    /** The confirmed home location, or null until a Bristol postcode has been checked. */
    val location: HomeLocation?
        get() = (postcodeStatus as? PostcodeStatus.Valid)?.location

    /** Save is only allowed once every question that applies has an answer. */
    val canSave: Boolean
        get() = location != null &&
                collectionDay != null &&
                blackBinThisWeek != null &&
                (!hasGardenWaste || greenBinThisWeek != null) &&
                !isSaving
}

/** Bristol collections happen Monday to Friday. */
val collectionWeekdays: List<DayOfWeek> = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
)
/** The reminder times we offer – simple choices beat a fiddly clock picker. */
val reminderTimeOptions: List<LocalTime> = listOf(18, 19, 20, 21).map { LocalTime.of(it, 0) }
/** The date of [day] in the current Monday–Sunday week (may be in the past). */
fun collectionDateThisWeek(day: DayOfWeek, today: LocalDate): LocalDate =
    today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .with(TemporalAdjusters.nextOrSame(day))

/**
 * Turns a simple yes/no answer into an anchor date for a fortnightly bin.
 * "Yes, this week" -> this week's collection date. "No" -> next week's.
 */
fun anchorFor(day: DayOfWeek, collectedThisWeek: Boolean, today: LocalDate): LocalDate {
    val thisWeek = collectionDateThisWeek(day, today)
    return if (collectedThisWeek) thisWeek else thisWeek.plusWeeks(1)
}

/** The reverse of [anchorFor]: given a saved anchor, is that bin due this week? */
fun isCollectedThisWeek(anchor: LocalDate, day: DayOfWeek, today: LocalDate): Boolean {
    val weeksApart = ChronoUnit.WEEKS.between(anchor, collectionDateThisWeek(day, today))
    return Math.floorMod(weeksApart, 2L) == 0L
}

/** Converts the finished answers into a [HouseholdSchedule], or null if something's missing. */
fun SetupUiState.toHouseholdSchedule(today: LocalDate): HouseholdSchedule? {
    val day = collectionDay ?: return null
    val blackThisWeek = blackBinThisWeek ?: return null
    val gardenAnchor = if (hasGardenWaste) {
        anchorFor(day, greenBinThisWeek ?: return null, today)
    } else {
        null
    }
    return HouseholdSchedule(
        collectionDay = day,
        rubbishAnchor = anchorFor(day, blackThisWeek, today),
        gardenAnchor = gardenAnchor
    )
}

/** Fills the setup screen back in from saved settings, so editing doesn't start from scratch. */
fun HouseholdSchedule.toSetupUiState(today: LocalDate, location: HomeLocation? = null): SetupUiState = SetupUiState(
    postcodeInput = location?.postcode.orEmpty(),
    postcodeStatus = location?.let { PostcodeStatus.Valid(it) } ?: PostcodeStatus.NotChecked,
    collectionDay = collectionDay,
    blackBinThisWeek = isCollectedThisWeek(rubbishAnchor, collectionDay, today),
    hasGardenWaste = gardenAnchor != null,
    greenBinThisWeek = gardenAnchor?.let { isCollectedThisWeek(it, collectionDay, today) }
)

/** Turns a lookup result into what the screen shows. `when` must cover every case, or it won't compile. */
fun PostcodeLookupResult.toPostcodeStatus(): PostcodeStatus = when (this) {
    is PostcodeLookupResult.Found -> PostcodeStatus.Valid(location)
    is PostcodeLookupResult.NotInBristol -> PostcodeStatus.Invalid(
        "That postcode is in ${councilName ?: "another council area"}. This app covers Bristol City Council only."
    )
    PostcodeLookupResult.NotFound -> PostcodeStatus.Invalid("We couldn't find that postcode. Check it and try again.")
    PostcodeLookupResult.InvalidFormat -> PostcodeStatus.Invalid("That doesn't look like a UK postcode – try something like BS1 5TR.")
    PostcodeLookupResult.NetworkError -> PostcodeStatus.Invalid("No connection. Check your internet and try again.")
}