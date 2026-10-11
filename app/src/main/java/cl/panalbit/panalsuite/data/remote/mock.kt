package cl.panalbit.panalsuite.data.remote

import android.content.Context
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Ticket
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDateTime
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

class MockInterceptor(private val context: Context) : Interceptor {

    private val gson = Gson()

    private val users: List<MockUser> by lazy { readAsset("users.json") }
    private val tickets: MutableList<Ticket> by lazy { readAsset<List<Ticket>>("tickets.json").toMutableList() }
    private val comments: MutableList<Comment> by lazy { readAsset<List<Comment>>("comments.json").toMutableList() }
    private val history: MutableList<HistoryEntry> by lazy { readAsset<List<HistoryEntry>>("history.json").toMutableList() }

    private inline fun <reified T> readAsset(fileName: String): T =

        context.assets.open("mock/$fileName").bufferedReader().use {
            gson.fromJson(it, object : TypeToken<T>() {}.type)
        }

    private fun bodyOf(request: Request): String {
        val buffer = Buffer()
        request.body?.writeTo(buffer)
        return buffer.readUtf8()
    }

    private fun respond(request: Request, code: Int, data: Any): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("MOCK")
            .body(gson.toJson(data).toResponseBody("application/json".toMediaType()))
            .build()

    private fun now() = LocalDateTime.now().toString().take(16)

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        val segments = request.url.encodedPath.trim('/').split("/")

        return when {
            segments == listOf("login") && method == "POST" -> login(request)
            segments == listOf("tickets") && method == "GET" -> respond(request, 200, tickets)
            segments == listOf("tickets") && method == "POST" -> createTicket(request)
            segments.size == 2 && segments[0] == "tickets" && method == "GET" -> getTicket(request, segments[1])
            segments.size == 2 && segments[0] == "tickets" && method == "PATCH" -> updateTicket(request, segments[1])
            segments.size == 3 && segments[2] == "comments" && method == "GET" ->
                respond(request, 200, comments.filter { it.ticketId == segments[1] })
            segments.size == 3 && segments[2] == "comments" && method == "POST" -> addComment(request, segments[1])
            segments.size == 3 && segments[2] == "history" && method == "GET" ->
                respond(request, 200, history.filter { it.ticketId == segments[1] })
            else -> respond(request, 404, mapOf("error" to "Route not found"))
        }
    }

    private fun login(request: Request): Response {
        val body = gson.fromJson(bodyOf(request), LoginRequest::class.java)
        val match = users.find { it.email == body.email && it.password == body.password }
        return if (match != null) {
            respond(request, 200, LoginResponse("mock-token-${match.user.id}", match.user))
        } else {
            respond(request, 401, mapOf("error" to "Invalid credentials"))
        }
    }

    private fun createTicket(request: Request): Response {
        val ticket = gson.fromJson(bodyOf(request), Ticket::class.java)
            .copy(id = "T-%03d".format(tickets.size + 1), createdAt = now(), updatedAt = now())
        tickets.add(0, ticket)
        history.add(HistoryEntry("h${history.size + 1}", ticket.id, ticket.requesterId, "Ticket created", now()))
        return respond(request, 201, ticket)
    }

    private fun getTicket(request: Request, id: String): Response {
        val ticket = tickets.find { it.id == id }
        return if (ticket != null) respond(request, 200, ticket)
        else respond(request, 404, mapOf("error" to "Ticket not found"))
    }

    private fun updateTicket(request: Request, id: String): Response {
        val update = gson.fromJson(bodyOf(request), TicketUpdate::class.java)
        val index = tickets.indexOfFirst { it.id == id }
        if (index < 0) return respond(request, 404, mapOf("error" to "Ticket not found"))

        val current = tickets[index]
        val updated = current.copy(
            status = update.status ?: current.status,
            assigneeId = update.assigneeId ?: current.assigneeId,
            updatedAt = now()
        )
        tickets[index] = updated

        update.status?.let {
            history.add(HistoryEntry("h${history.size + 1}", id, update.updatedBy, "Status changed to $it", now()))
        }
        update.assigneeId?.let {
            history.add(HistoryEntry("h${history.size + 1}", id, update.updatedBy, "Assigned to $it", now()))
        }
        return respond(request, 200, updated)
    }

    private fun addComment(request: Request, ticketId: String): Response {
        val comment = gson.fromJson(bodyOf(request), Comment::class.java)
            .copy(id = "c${comments.size + 1}", ticketId = ticketId, createdAt = now())
        comments.add(comment)
        return respond(request, 201, comment)
    }
}