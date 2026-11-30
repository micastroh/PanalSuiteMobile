package cl.panalbit.panalsuite.data.remote

import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Ticket
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Direcciones de los microservicios propios. */
object ApiConfig {
    // Emulador de Android Studio: 10.0.2.2 es el PC donde corren los microservicios.
    // Celular real: reemplaza por la IP del PC en la red WiFi (ej. "192.168.1.20").
    const val HOST = "10.0.2.2"
    const val AUTH_BASE_URL = "http://$HOST:8081/"
    const val TICKETS_BASE_URL = "http://$HOST:8082/"

    // API externa (feriados). No usa el token de la sesión.
    const val HOLIDAYS_BASE_URL = "https://date.nager.at/"
    const val HOLIDAYS_COUNTRY = "CL"
}

/** auth-service (puerto 8081). */
interface AuthApi {
    @POST("login") suspend fun login(@Body request: LoginRequest): LoginResponse
}

/** tickets-service (puerto 8082). */
interface TicketsApi {
    @GET("tickets") suspend fun getTickets(): List<Ticket>
    @GET("tickets/{id}") suspend fun getTicket(@Path("id") id: String): Ticket
    @POST("tickets") suspend fun createTicket(@Body request: CreateTicketRequest): Ticket
    @PATCH("tickets/{id}") suspend fun updateTicket(@Path("id") id: String, @Body update: TicketUpdate): Ticket
    @DELETE("tickets/{id}") suspend fun deleteTicket(@Path("id") id: String)
    @GET("tickets/{id}/comments") suspend fun getComments(@Path("id") id: String): List<Comment>
    @POST("tickets/{id}/comments") suspend fun addComment(@Path("id") id: String, @Body comment: CommentRequest): Comment
    @GET("tickets/{id}/history") suspend fun getHistory(@Path("id") id: String): List<HistoryEntry>
}

class ApiServices(val auth: AuthApi, val tickets: TicketsApi)

object ApiClient {
    /** Cliente aparte, sin interceptor: el token de la sesión nunca se envía a la API externa. */
    fun createHolidaysApi(): HolidaysApi = Retrofit.Builder()
        .baseUrl(ApiConfig.HOLIDAYS_BASE_URL)
        .client(OkHttpClient())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(HolidaysApi::class.java)

    /** [tokenProvider] entrega el token de la sesión actual (o null si no hay sesión). */
    fun create(tokenProvider: () -> String?): ApiServices {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = tokenProvider()
                val request = if (token != null) {
                    chain.request().newBuilder().header("Authorization", "Bearer $token").build()
                } else {
                    chain.request()
                }
                chain.proceed(request)
            }
            .build()
        fun retrofit(baseUrl: String) = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return ApiServices(
            auth = retrofit(ApiConfig.AUTH_BASE_URL).create(AuthApi::class.java),
            tickets = retrofit(ApiConfig.TICKETS_BASE_URL).create(TicketsApi::class.java)
        )
    }
}
