package com.example.britstolconnect.bins.data

import java.time.LocalDate

/**
 * Where the rest of the app gets bin collections from.
 * The UI only knows about this interface, never about where the data really comes from,
 * so we can swap the simulated version for a live council API later without touching any screens.
 */
interface BinRepository {
    suspend fun upcomingCollections(
        household: HouseholdSchedule,
        from: LocalDate,
        weeksAhead: Int
    ): List<BinCollection>
}

/** Generates collections locally from the household's schedule rules (no internet needed). */
class SimulatedBinRepository(
    private val pausedDays: Set<LocalDate> = DemoData.festivePause
) : BinRepository {

    override suspend fun upcomingCollections(
        household: HouseholdSchedule,
        from: LocalDate,
        weeksAhead: Int
    ): List<BinCollection> =
        ScheduleGenerator.upcomingCollections(household, from, weeksAhead, pausedDays)
}