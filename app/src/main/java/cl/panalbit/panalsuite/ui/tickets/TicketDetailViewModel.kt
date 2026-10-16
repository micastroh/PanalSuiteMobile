package cl.panalbit.panalsuite.ui.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.domain.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val ticket: Ticket? = null,
    val comments: List<Comment> = emptyList(),
    val history: List<HistoryEntry> = emptyList()
)

enum class DetailMessage { SAVED, QUEUED, FORBIDDEN, ERROR }

class TicketDetailViewModel(
    val repository: TicketRepository,
    private val authRepository: AuthRepository,
    val ticketId: String
) : ViewModel() {

    val state: StateFlow<DetailUiState> = combine(
        repository.observeTicket(ticketId),
        repository.observeComments(ticketId),
        repository.observeHistory(ticketId)
    ) { ticket, comments, history ->
        DetailUiState(ticket, comments, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    val _message = MutableStateFlow<DetailMessage?>(null)
    val message: StateFlow<DetailMessage?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            _user.value = authRepository.session.first()?.user
            repository.refreshDetail(ticketId)
        }
    }
}