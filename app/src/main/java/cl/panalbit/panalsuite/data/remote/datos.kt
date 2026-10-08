package cl.panalbit.panalsuite.data.remote

import cl.panalbit.panalsuite.domain.User

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val user: User)
data class MockUser(val email: String, val password: String, val user: User)