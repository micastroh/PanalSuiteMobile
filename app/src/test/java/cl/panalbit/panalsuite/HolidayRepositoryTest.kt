package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.data.remote.HolidayDto
import cl.panalbit.panalsuite.data.remote.HolidaysApi
import cl.panalbit.panalsuite.data.repository.HolidayRepository
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRepositoryTest {

    private class FakeHolidaysApi(var fail: Boolean = false) : HolidaysApi {
        var calls = 0
        var lastCountry: String? = null

        override suspend fun getHolidays(year: Int, countryCode: String): List<HolidayDto> {
            calls++
            lastCountry = countryCode
            if (fail) throw IOException("no network")
            return listOf(HolidayDto("$year-09-18", "Independencia Nacional", "Independence Day"))
        }
    }

    @Test
    fun holidaysAreMappedToDomainWithLocalName() = runBlocking {
        val api = FakeHolidaysApi()
        val result = HolidayRepository(api, "CL").holidaysOf(2026)

        assertTrue(result.isSuccess)
        val holiday = result.getOrThrow().single()
        assertEquals(LocalDate.of(2026, 9, 18), holiday.date)
        assertEquals("Independencia Nacional", holiday.name)
        assertEquals("CL", api.lastCountry)
    }

    @Test
    fun secondCallForTheSameYearUsesTheCache() = runBlocking {
        val api = FakeHolidaysApi()
        val repository = HolidayRepository(api, "CL")

        repository.holidaysOf(2026)
        repository.holidaysOf(2026)

        assertEquals(1, api.calls)
    }

    @Test
    fun failureIsReturnedAndNotCached() = runBlocking {
        val api = FakeHolidaysApi(fail = true)
        val repository = HolidayRepository(api, "CL")

        assertTrue(repository.holidaysOf(2026).isFailure)

        api.fail = false
        assertTrue(repository.holidaysOf(2026).isSuccess)
        assertEquals(2, api.calls)
    }
}
