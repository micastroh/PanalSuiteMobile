package cl.panalbit.panalsuite.data.repository

import cl.panalbit.panalsuite.data.remote.ApiConfig
import cl.panalbit.panalsuite.data.remote.HolidaysApi
import cl.panalbit.panalsuite.domain.Holiday
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Public holidays from the external API (Nager.Date).
 * Kept in memory only, so it never mixes with the local Room data or the own microservices.
 */
class HolidayRepository(
    private val api: HolidaysApi,
    private val countryCode: String = ApiConfig.HOLIDAYS_COUNTRY
) {
    private val cache = mutableMapOf<Int, List<Holiday>>()
    private val lock = Mutex()

    suspend fun holidaysOf(year: Int): Result<List<Holiday>> = lock.withLock {
        cache[year]?.let { return@withLock Result.success(it) }
        try {
            val holidays = api.getHolidays(year, countryCode)
                .map { Holiday(LocalDate.parse(it.date), it.localName ?: it.name ?: "Feriado") }
            cache[year] = holidays
            Result.success(holidays)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
