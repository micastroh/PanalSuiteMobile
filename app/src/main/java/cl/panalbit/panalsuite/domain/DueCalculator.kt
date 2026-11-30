package cl.panalbit.panalsuite.domain

import java.time.DayOfWeek
import java.time.LocalDate

data class Holiday(val date: LocalDate, val name: String)

/**
 * Estimated resolution deadline of a ticket.
 * [holidaysAvailable] is false when the external API could not be reached
 * (the deadline then only skips weekends).
 */
data class DueEstimate(
    val dueDate: LocalDate,
    val slaDays: Int,
    val skippedHolidays: List<Holiday>,
    val holidaysAvailable: Boolean
)

object DueCalculator {

    /** Business days allowed to resolve a ticket, by priority. */
    fun slaBusinessDays(priority: Priority): Int = when (priority) {
        Priority.CRITICAL -> 1
        Priority.HIGH -> 2
        Priority.MEDIUM -> 3
        Priority.LOW -> 5
    }

    fun isBusinessDay(date: LocalDate, holidays: Set<LocalDate>): Boolean =
        date.dayOfWeek != DayOfWeek.SATURDAY &&
                date.dayOfWeek != DayOfWeek.SUNDAY &&
                date !in holidays

    /** Counts [businessDays] business days after [start] (the start day itself is not counted). */
    fun dueDate(start: LocalDate, businessDays: Int, holidays: Set<LocalDate>): LocalDate {
        require(businessDays >= 0) { "businessDays must not be negative" }
        var date = start
        var remaining = businessDays
        while (remaining > 0) {
            date = date.plusDays(1)
            if (isBusinessDay(date, holidays)) remaining--
        }
        return date
    }

    /** [holidays] is null when the holidays could not be loaded. */
    fun estimate(start: LocalDate, priority: Priority, holidays: List<Holiday>?): DueEstimate {
        val days = slaBusinessDays(priority)
        val dates = holidays.orEmpty().map { it.date }.toSet()
        val due = dueDate(start, days, dates)
        val skipped = holidays.orEmpty()
            .filter { it.date > start && it.date <= due }
            .filter { it.date.dayOfWeek != DayOfWeek.SATURDAY && it.date.dayOfWeek != DayOfWeek.SUNDAY }
            .distinctBy { it.date }
            .sortedBy { it.date }
        return DueEstimate(due, days, skipped, holidaysAvailable = holidays != null)
    }
}
