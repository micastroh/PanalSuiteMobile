package cl.panalbit.panalsuite.data.remote

import android.content.Context
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Role
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.domain.User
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

/**
 * Simula el backend de PanalSuite con datos ficticios. Valida el token y los permisos por rol,
 * igual que lo haría la API real.
 */
class MockInterceptor(private val context: Context) : Interceptor {

    private val gson = Gson()

    private val users: List<MockUser> by lazy { readAsset("usuarios.json") }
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

    private fun error(request: Request, code: Int, message: String) =
        respond(request, code, mapOf("error" to message))

    private fun now() = LocalDateTime.now().toString().take(16)

    private fun userFrom(request: Request): User? {
        val token = request.header("Authorization")?.removePrefix("Bearer ")?.trim() ?: return null
        return users.firstOrNull { "mock-token-${it.user.id}" == token }?.user
    }

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        val segments = request.url.encodedPath.trim('/').split("/")

        if (segments == listOf("login") && method == "POST") return login(request)

        val user = userFrom(request) ?: return error(request, 401, "Sesión inválida")

        return when {
            segments == listOf("tickets") && method == "GET" -> listTickets(request, user)
            segments == listOf("tickets") && method == "POST" -> createTicket(request, user)
            segments.size == 2 && segments[0] == "tickets" && method == "GET" -> getTicket(request, segments[1])
            segments.size == 2 && segments[0] == "tickets" && method == "PATCH" -> updateTicket(request, segments[1], user)
            segments.size == 3 && segments[2] == "comments" && method == "GET" ->
                respond(request, 200, comments.filter { it.ticketId == segments[1] })
            segments.size == 3 && segments[2] == "comments" && method == "POST" ->
                addComment(request, segments[1], user)
            segments.size == 3 && segments[2] == "history" && method == "GET" ->
                respond(request, 200, history.filter { it.ticketId == segments[1] })
            else -> error(request, 404, "Ruta no encontrada")
        }
    }

    private fun login(request: Request): Response {
        val body = gson.fromJson(bodyOf(request), LoginRequest::class.java)
        val match = users.find { it.email == body.email && it.password == body.password }
        return if (match != null) {
            respond(request, 200, LoginResponse("mock-token-${match.user.id}", match.user))
        } else {
            error(request, 401, "Credenciales inválidas")
        }
    }

    /** El solicitante solo ve sus propias solicitudes; los demás perfiles ven todas. */
    private fun listTickets(request: Request, user: User): Response {
        val visible = if (user.role == Role.REQUESTER) tickets.filter { it.requesterId == user.id } else tickets
        return respond(request, 200, visible)
    }

    private fun createTicket(request: Request, user: User): Response {
        if (!Permissions.canCreate(user.role)) return error(request, 403, "Sin permiso para crear solicitudes")
        val body = gson.fromJson(bodyOf(request), CreateTicketRequest::class.java)
        val timestamp = now()
        val ticket = Ticket(
            id = "T-%03d".format(tickets.size + 1),
            flowType = body.flowType,
            category = body.category,
            priority = body.priority,
            status = Status.NEW,
            createdAt = timestamp,
            updatedAt = timestamp,
            branch = body.branch,
            requesterId = user.id,
            resolverTeam = body.resolverTeam,
            assigneeId = null,
            description = body.description
        )
        tickets.add(0, ticket)
        history.add(HistoryEntry("h${history.size + 1}", ticket.id, user.name, "Solicitud creada", timestamp))
        return respond(request, 201, ticket)
    }

    private fun getTicket(request: Request, id: String): Response {
        val ticket = tickets.find { it.id == id }
        return if (ticket != null) respond(request, 200, ticket)
        else error(request, 404, "Solicitud no encontrada")
    }

    private fun updateTicket(request: Request, id: String, user: User): Response {
        val update = gson.fromJson(bodyOf(request), TicketUpdate::class.java)
        if (update.status != null && !Permissions.canResolve(user.role)) {
            return error(request, 403, "Sin permiso para cambiar el estado")
        }
        if (update.assigneeId != null && !Permissions.canAssign(user.role)) {
            return error(request, 403, "Sin permiso para asignar")
        }
        val index = tickets.indexOfFirst { it.id == id }
        if (index < 0) return error(request, 404, "Solicitud no encontrada")

        val current = tickets[index]
        val updated = current.copy(
            status = update.status ?: current.status,
            assigneeId = update.assigneeId ?: current.assigneeId,
            updatedAt = now()
        )
        tickets[index] = updated

        update.status?.let {
            history.add(HistoryEntry("h${history.size + 1}", id, user.name, "Estado cambiado a $it", now()))
        }
        update.assigneeId?.let {
            history.add(HistoryEntry("h${history.size + 1}", id, user.name, "Asignada a $it", now()))
        }
        return respond(request, 200, updated)
    }

    private fun addComment(request: Request, ticketId: String, user: User): Response {
        if (!Permissions.canComment(user.role)) return error(request, 403, "Sin permiso para comentar")
        val body = gson.fromJson(bodyOf(request), CommentRequest::class.java)
        val comment = Comment("c${comments.size + 1}", ticketId, user.name, body.text, now())
        comments.add(comment)
        return respond(request, 201, comment)
    }
}
