package cl.panalbit.panalsuite.ui.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.SaveResult
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Status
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
import retrofit2.HttpException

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

fun TicketDetailViewModel.changeStatus(newStatus: Status) {
    val ticket = state.value.ticket ?: return
    val author = _user.value?.name ?: return
    if (ticket.status == newStatus) return
    viewModelScope.launch {
        repository.changeStatus(ticket, newStatus, author).report(this@changeStatus)
    }
}

fun TicketDetailViewModel.sendComment(text: String) {
    val clean = text.trim()
    val author = _user.value?.name ?: return
    if (clean.isEmpty()) return
    viewModelScope.launch {
        repository.addComment(ticketId, author, clean).report(this@sendComment)
    }
}

fun TicketDetailViewModel.onMessageShown() {
    _message.value = null
}

private fun Result<SaveResult>.report(viewModel: TicketDetailViewModel) {
    viewModel._message.value = fold(
        onSuccess = { if (it == SaveResult.SYNCED) DetailMessage.SAVED else DetailMessage.QUEUED },
        onFailure = { if (it is HttpException && it.code() == 403) DetailMessage.FORBIDDEN else DetailMessage.ERROR }
    )
}