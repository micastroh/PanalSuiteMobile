package cl.panalbit.panalsuite.ui.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.remote.CreateTicketRequest
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Priority
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

enum class CreateError { EMPTY_FIELDS, NETWORK, FORBIDDEN, UNKNOWN }

data class CreateUiState(
    val isLoading: Boolean = false,
    val error: CreateError? = null,
    val created: Boolean = false
)

class CreateTicketViewModel(
    private val repository: TicketRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CreateUiState())
    val state: StateFlow<CreateUiState> = _state.asStateFlow()

    fun create(
        flow: String,
        category: String,
        branch: String,
        priority: Priority,
        description: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (_state.value.isLoading) return
        if (listOf(flow, category, branch, description).any { it.isBlank() }) {
            _state.update { it.copy(error = CreateError.EMPTY_FIELDS) }
            return
        }
        viewModelScope.launch {
            val user = authRepository.session.first()?.user ?: return@launch
            _state.update { it.copy(isLoading = true, error = null) }
            val request = CreateTicketRequest(
                flowType = flow.trim(),
                category = category.trim(),
                priority = priority,
                branch = branch.trim(),
                requesterId = user.id,
                resolverTeam = "Soporte TI",
                description = description.trim(),
                latitude = latitude,
                longitude = longitude
            )
            repository.createTicket(request)
                .onSuccess { _state.update { it.copy(isLoading = false, created = true) } }
                .onFailure { e ->
                    val error = when {
                        e is HttpException && e.code() == 403 -> CreateError.FORBIDDEN
                        e is IOException -> CreateError.NETWORK
                        else -> CreateError.UNKNOWN
                    }
                    _state.update { it.copy(isLoading = false, error = error) }
                }
        }
    }
}
