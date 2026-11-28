package cl.panalbit.panalsuite.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/** One item of the Nager.Date response. Fields we do not use are ignored by Gson. */
data class HolidayDto(
    val date: String,
    val localName: String?,
    val name: String?
)

/** External API: https://date.nager.at (public holidays, no API key). */
interface HolidaysApi {
    @GET("api/v3/PublicHolidays/{year}/{countryCode}")
    suspend fun getHolidays(
        @Path("year") year: Int,
        @Path("countryCode") countryCode: String
    ): List<HolidayDto>
}
