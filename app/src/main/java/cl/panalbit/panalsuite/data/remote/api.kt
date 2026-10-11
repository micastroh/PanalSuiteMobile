package cl.panalbit.panalsuite.data.remote

import android.content.Context
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Ticket
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @POST("login") suspend fun login(@Body request: LoginRequest): LoginResponse
    @GET("tickets") suspend fun getTickets(): List<Ticket>
    @GET("tickets/{id}") suspend fun getTicket(@Path("id") id: String): Ticket
    @POST("tickets") suspend fun createTicket(@Body ticket: Ticket): Ticket
    @PATCH("tickets/{id}") suspend fun updateTicket(@Path("id") id: String, @Body update: TicketUpdate): Ticket
    @GET("tickets/{id}/comments") suspend fun getComments(@Path("id") id: String): List<Comment>
    @POST("tickets/{id}/comments") suspend fun addComment(@Path("id") id: String, @Body comment: Comment): Comment
    @GET("tickets/{id}/history") suspend fun getHistory(@Path("id") id: String): List<HistoryEntry>

}



object ApiClient {
    fun create(context: Context): ApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(MockInterceptor(context.applicationContext))
            .build()
        return Retrofit.Builder()
            .baseUrl("https://mock.panalsuite.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)

    }

}