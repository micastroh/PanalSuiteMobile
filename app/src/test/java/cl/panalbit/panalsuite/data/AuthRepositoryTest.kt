package cl.panalbit.panalsuite.data

import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.SessionManager
import cl.panalbit.panalsuite.data.remote.AuthApi
import cl.panalbit.panalsuite.data.remote.LoginRequest
import cl.panalbit.panalsuite.data.remote.LoginResponse
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.testutil.TestData
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException

class AuthRepositoryTest {

    private val api = mockk<AuthApi>()
    private val sessionManager = mockk<SessionManager>()
    private val db = mockk<AppDatabase>()

    private fun createRepository(): AuthRepository {
        every { sessionManager.session } returns flowOf(null)
        return AuthRepository(api, sessionManager, db)
    }

    @Test fun successfulLoginSavesTheSessionAndReturnsTheUser() = runTest {
        coEvery { api.login(LoginRequest("isidora@demo.cl", "Demo1234")) } returns
            LoginResponse("token-123", TestData.supervisor)
        coEvery { sessionManager.save(any(), any()) } just Runs

        val result = createRepository().login("isidora@demo.cl", "Demo1234")

        assertEquals(TestData.supervisor, result.getOrNull())
        coVerify { sessionManager.save("token-123", TestData.supervisor) }
    }

    @Test fun wrongCredentialsReturnFailureWithoutSavingTheSession() = runTest {
        coEvery { api.login(any()) } throws TestData.httpException(401)

        val result = createRepository().login("isidora@demo.cl", "Wrong1234")

        assertTrue(result.exceptionOrNull() is HttpException)
        coVerify(exactly = 0) { sessionManager.save(any(), any()) }
    }

    @Test fun networkErrorReturnsFailure() = runTest {
        coEvery { api.login(any()) } throws IOException("offline")

        val result = createRepository().login("isidora@demo.cl", "Demo1234")

        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test fun logoutClearsTheSessionAndTheLocalDatabase() = runTest {
        coEvery { sessionManager.clear() } just Runs
        every { db.clearAllTables() } just Runs

        createRepository().logout()

        coVerify { sessionManager.clear() }
        verify { db.clearAllTables() }
    }
}
