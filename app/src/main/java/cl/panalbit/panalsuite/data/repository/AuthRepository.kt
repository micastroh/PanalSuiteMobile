package cl.panalbit.panalsuite.data.repository

import cl.panalbit.panalsuite.data.local.SessionManager
import cl.panalbit.panalsuite.data.remote.ApiService
import cl.panalbit.panalsuite.data.remote.LoginRequest
import cl.panalbit.panalsuite.domain.User
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val api: ApiService,
    private val session: SessionManager
) {
    val currentUser: Flow<User?> = session.user

    suspend fun login(email: String, password: String): Result<User> = safeApiCall {
        val response = api.login(LoginRequest(email, password))
        session.save(response.token, response.user)
        response.user
    }

    suspend fun logout() = session.clear()
}