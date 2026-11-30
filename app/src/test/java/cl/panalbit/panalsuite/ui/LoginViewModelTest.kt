package cl.panalbit.panalsuite.ui

import cl.panalbit.panalsuite.data.local.Session
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.domain.FieldError
import cl.panalbit.panalsuite.testutil.MainDispatcherRule
import cl.panalbit.panalsuite.testutil.TestData
import cl.panalbit.panalsuite.ui.login.LoginError
import cl.panalbit.panalsuite.ui.login.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = mockk<AuthRepository>()

    private fun createViewModel(savedSession: Session? = null): LoginViewModel {
        every { repository.session } returns flowOf(savedSession)
        return LoginViewModel(repository)
    }

    @Test fun emailIsFilteredAndValidated() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("a b@c.cl")
        assertEquals("ab@c.cl", viewModel.state.value.email)
        assertNull(viewModel.state.value.emailError)

        viewModel.onEmailChanged("ab@")
        assertEquals(FieldError.INVALID_EMAIL, viewModel.state.value.emailError)
    }

    @Test fun emailIsLimitedToMaxLength() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("a".repeat(100))
        assertEquals(60, viewModel.state.value.email.length)
    }

    @Test fun shortPasswordShowsError() {
        val viewModel = createViewModel()
        viewModel.onPasswordChanged("abc")
        assertEquals(FieldError.TOO_SHORT, viewModel.state.value.passwordError)
        viewModel.onPasswordChanged("")
        assertNull(viewModel.state.value.passwordError)
    }

    @Test fun loginWithInvalidFieldsDoesNotCallTheRepository() {
        val viewModel = createViewModel()
        viewModel.login()

        assertEquals(FieldError.EMPTY, viewModel.state.value.emailError)
        assertEquals(FieldError.EMPTY, viewModel.state.value.passwordError)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test fun successfulLoginExposesTheUserAndCanBeHandled() {
        coEvery { repository.login("isidora@demo.cl", "Demo1234") } returns Result.success(TestData.supervisor)
        val viewModel = createViewModel()
        viewModel.onEmailChanged("isidora@demo.cl")
        viewModel.onPasswordChanged("Demo1234")

        viewModel.login()

        assertEquals(TestData.supervisor, viewModel.state.value.loggedUser)
        assertFalse(viewModel.state.value.isLoading)
        viewModel.onLoginHandled()
        assertNull(viewModel.state.value.loggedUser)
    }

    @Test fun wrongCredentialsShowInvalidCredentialsError() {
        coEvery { repository.login(any(), any()) } returns Result.failure(TestData.httpException(401))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("isidora@demo.cl")
        viewModel.onPasswordChanged("Wrong1234")

        viewModel.login()

        assertEquals(LoginError.INVALID_CREDENTIALS, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test fun networkFailureShowsNetworkError() {
        coEvery { repository.login(any(), any()) } returns Result.failure(IOException("offline"))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("isidora@demo.cl")
        viewModel.onPasswordChanged("Demo1234")

        viewModel.login()

        assertEquals(LoginError.NETWORK, viewModel.state.value.error)
    }

    @Test fun unexpectedFailureShowsUnknownError() {
        coEvery { repository.login(any(), any()) } returns Result.failure(IllegalStateException("boom"))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("isidora@demo.cl")
        viewModel.onPasswordChanged("Demo1234")

        viewModel.login()

        assertEquals(LoginError.UNKNOWN, viewModel.state.value.error)
    }

    @Test fun savedSessionSkipsTheLoginScreen() {
        val viewModel = createViewModel(Session("token", TestData.admin))
        assertTrue(viewModel.state.value.loggedUser == TestData.admin)
    }
}
