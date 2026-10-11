package cl.panalbit.panalsuite.data.repository

import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.Session
import cl.panalbit.panalsuite.data.local.SessionManager
import cl.panalbit.panalsuite.data.remote.ApiService
import cl.panalbit.panalsuite.data.remote.LoginRequest
import cl.panalbit.panalsuite.domain.User
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AuthRepository(
    private val api: ApiService,
    private val sessionManager: SessionManager,
    private val db: AppDatabase
) {
    val session: Flow<Session?> = sessionManager.session

    suspend fun login(email: String, password: String): Result<User> =
        try {
            val response = api.login(LoginRequest(email, password))
            sessionManager.save(response.token, response.user)
            Result.success(response.user)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        }

    suspend fun logout() {
        sessionManager.clear()
        withContext(Dispatchers.IO) { db.clearAllTables() }
    }
}
