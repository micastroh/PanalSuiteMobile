package cl.panalbit.panalsuite.testutil

import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Role
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.domain.User
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

object TestData {
    val requester = User("u4", "Pedro Díaz", Role.REQUESTER, "Tiendas")
    val supervisor = User("u2", "Isidora Carreno", Role.SUPERVISOR, "Soporte TI")
    val admin = User("u5", "Admin Demo", Role.ADMIN, "TI")

    fun ticket(
        id: String = "T-001",
        status: Status = Status.NEW,
        priority: Priority = Priority.HIGH,
        createdAt: String = "2026-10-02T09:00",
        description: String = "Caja sin conexión",
        branch: String = "Farmacia Centro",
        category: String = "Falla de red"
    ) = Ticket(
        id = id, flowType = "Mesa de ayuda", category = category, priority = priority, status = status,
        createdAt = createdAt, updatedAt = createdAt, branch = branch, requesterId = "u4",
        resolverTeam = "Soporte TI", assigneeId = null, description = description
    )

    fun httpException(code: Int) = HttpException(
        Response.error<Any>(code, "".toResponseBody("application/json".toMediaType()))
    )
}
