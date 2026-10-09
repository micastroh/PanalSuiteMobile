package cl.panalbit.panalsuite.data.remote

import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.User

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val user: User)
data class TicketUpdate(
    val status: Status? = null,
    val assigneeId: String? = null,
    val updatedBy: String
)
data class MockUser(val email: String, val password: String, val user: User)