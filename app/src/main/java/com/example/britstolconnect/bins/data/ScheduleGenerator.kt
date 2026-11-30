package com.example.britstolconnect.bins.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Works out a household's upcoming bin collections from a few simple rules.
 *
 * Steps:
 *  1. Find the next normal collection day on or after [from].
 *  2. Step forward one week at a time.
 *  3. For each week, keep only the bins due that week
 *     (weekly bins every week, fortnightly bins every other week).
 *  4. If crews aren't working on a day earlier that week (e.g. Christmas Day),
 *     push the collection one day later per lost day ("slip-a-day" rule).
 */
object ScheduleGenerator {

    fun upcomingCollections(
        schedule: HouseholdSchedule,
        from: LocalDate,
        weeksAhead: Int,
        pausedDays: Set<LocalDate> = emptySet()
    ): List<BinCollection> {
        val firstCollectionDay = from.with(TemporalAdjusters.nextOrSame(schedule.collectionDay))

        return generateSequence(firstCollectionDay) { it.plusWeeks(1) }
            .take(weeksAhead)
            .flatMap { normalDate ->
                BinType.entries
                    .filter { binType -> isDueThatWeek(binType, normalDate, schedule) }
                    .map { binType -> BinCollection(binType, shiftForPausedDays(normalDate, pausedDays)) }
            }
            .toList()
    }

    /** True if [binType] is collected in the week of [date] for this household. */
    private fun isDueThatWeek(binType: BinType, date: LocalDate, schedule: HouseholdSchedule): Boolean {
        val anchor = when (binType) {
            BinType.RECYCLING, BinType.FOOD -> return true          // weekly: always due
            BinType.RUBBISH -> schedule.rubbishAnchor
            BinType.GARDEN -> schedule.gardenAnchor ?: return false // no subscription: never due
        }
        val weeksApart = ChronoUnit.WEEKS.between(anchor, date)
        // floorMod (not %) so dates BEFORE the anchor still work: floorMod(-2, 2) == 0
        return Math.floorMod(weeksApart, binType.frequency.intervalWeeks.toLong()) == 0L
    }

    /**
     * "Slip-a-day" rule: every paused day from Monday up to the collection day
     * pushes that week's collection one day later. If the new date is itself
     * paused (e.g. New Year's Day), keep moving forward until it isn't.
     */
    fun shiftForPausedDays(date: LocalDate, pausedDays: Set<LocalDate>): LocalDate {
        val weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val pausedEarlierInWeek = pausedDays.count { it in weekStart..date }

        return generateSequence(date.plusDays(pausedEarlierInWeek.toLong())) { it.plusDays(1) }
            .first { it !in pausedDays }
    }
}