package cl.panalbit.panalsuite.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.domain.FieldError
import cl.panalbit.panalsuite.domain.User
import cl.panalbit.panalsuite.domain.Validators
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

enum class LoginError { INVALID_CREDENTIALS, NETWORK, UNKNOWN }

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: FieldError? = null,
    val passwordError: FieldError? = null,
    val isLoading: Boolean = false,
    val error: LoginError? = null,
    val loggedUser: User? = null
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    init {
        // Skip the login screen when there is a saved session
        viewModelScope.launch {
            repository.session.first()?.let { saved ->
                _state.update { it.copy(loggedUser = saved.user) }
            }
        }
    }

    fun onEmailChanged(value: String) {
        val filtered = Validators.filterEmail(value).take(Validators.MAX_EMAIL_LENGTH)
        _state.update {
            it.copy(
                email = filtered,
                emailError = if (filtered.isEmpty()) null else Validators.validateEmail(filtered),
                error = null
            )
        }
    }

    fun onPasswordChanged(value: String) {
        val filtered = Validators.filterPassword(value).take(Validators.MAX_PASSWORD_LENGTH)
        _state.update {
            it.copy(
                password = filtered,
                passwordError = if (filtered.isEmpty()) null else Validators.validatePassword(filtered),
                error = null
            )
        }
    }

    fun login() {
        val current = _state.value
        if (current.isLoading) return

        val emailError = Validators.validateEmail(current.email)
        val passwordError = Validators.validatePassword(current.password)
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.login(current.email, current.password)
                .onSuccess { user -> _state.update { it.copy(isLoading = false, loggedUser = user) } }
                .onFailure { e -> _state.update { it.copy(isLoading = false, error = e.toLoginError()) } }
        }
    }

    fun onLoginHandled() {
        _state.update { it.copy(loggedUser = null) }
    }
}

private fun Throwable.toLoginError(): LoginError = when {
    this is HttpException && code() == 401 -> LoginError.INVALID_CREDENTIALS
    this is IOException -> LoginError.NETWORK
    else -> LoginError.UNKNOWN
}
