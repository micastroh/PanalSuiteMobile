package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.domain.DueCalculator
import cl.panalbit.panalsuite.domain.Holiday
import cl.panalbit.panalsuite.domain.Priority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DueCalculatorTest {

    // 2026-10-01 is a Thursday.
    private val thursday = LocalDate.of(2026, 10, 1)
    private val friday = LocalDate.of(2026, 10, 2)
    private val saturday = LocalDate.of(2026, 10, 3)
    private val monday = LocalDate.of(2026, 10, 5)

    @Test
    fun dueDateWithZeroDaysIsTheStartDate() {
        assertEquals(friday, DueCalculator.dueDate(friday, 0, emptySet()))
    }

    @Test
    fun dueDateCountsNextBusinessDay() {
        assertEquals(friday, DueCalculator.dueDate(thursday, 1, emptySet()))
    }

    @Test
    fun dueDateSkipsWeekend() {
        assertEquals(monday, DueCalculator.dueDate(friday, 1, emptySet()))
    }

    @Test
    fun dueDateSkipsHoliday() {
        val tuesday = LocalDate.of(2026, 10, 6)
        val wednesday = LocalDate.of(2026, 10, 7)
        assertEquals(tuesday, DueCalculator.dueDate(friday, 2, emptySet()))
        assertEquals(wednesday, DueCalculator.dueDate(friday, 2, setOf(monday)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun dueDateRejectsNegativeDays() {
        DueCalculator.dueDate(friday, -1, emptySet())
    }

    @Test
    fun isBusinessDayDetectsWeekendsAndHolidays() {
        assertTrue(DueCalculator.isBusinessDay(monday, emptySet()))
        assertFalse(DueCalculator.isBusinessDay(saturday, emptySet()))
        assertFalse(DueCalculator.isBusinessDay(monday, setOf(monday)))
    }

    @Test
    fun slaGetsShorterWithHigherPriority() {
        assertEquals(1, DueCalculator.slaBusinessDays(Priority.CRITICAL))
        assertEquals(2, DueCalculator.slaBusinessDays(Priority.HIGH))
        assertEquals(3, DueCalculator.slaBusinessDays(Priority.MEDIUM))
        assertEquals(5, DueCalculator.slaBusinessDays(Priority.LOW))
    }

    @Test
    fun estimateReportsOnlyWeekdayHolidaysInsideTheRange() {
        val holidays = listOf(
            Holiday(monday, "Feriado lunes"),
            Holiday(saturday, "Feriado sábado"),
            Holiday(LocalDate.of(2026, 12, 25), "Navidad")
        )
        val estimate = DueCalculator.estimate(friday, Priority.HIGH, holidays)

        assertEquals(LocalDate.of(2026, 10, 7), estimate.dueDate)
        assertEquals(2, estimate.slaDays)
        assertTrue(estimate.holidaysAvailable)
        assertEquals(listOf("Feriado lunes"), estimate.skippedHolidays.map { it.name })
    }

    @Test
    fun estimateWithoutHolidaysOnlySkipsWeekends() {
        val estimate = DueCalculator.estimate(friday, Priority.CRITICAL, null)

        assertEquals(monday, estimate.dueDate)
        assertFalse(estimate.holidaysAvailable)
        assertTrue(estimate.skippedHolidays.isEmpty())
    }
}
