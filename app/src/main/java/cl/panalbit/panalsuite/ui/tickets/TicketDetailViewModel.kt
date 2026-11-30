package cl.panalbit.panalsuite.ui.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.HolidayRepository
import cl.panalbit.panalsuite.data.repository.SaveResult
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.DueCalculator
import cl.panalbit.panalsuite.domain.DueEstimate
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.domain.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import retrofit2.HttpException

data class DetailUiState(
    val ticket: Ticket? = null,
    val comments: List<Comment> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val due: DueEstimate? = null
)

enum class DetailMessage { SAVED, QUEUED, FORBIDDEN, ERROR }

class TicketDetailViewModel(
    private val repository: TicketRepository,
    private val authRepository: AuthRepository,
    private val holidayRepository: HolidayRepository,
    private val ticketId: String
) : ViewModel() {

    private val dueEstimate = MutableStateFlow<DueEstimate?>(null)

    val state: StateFlow<DetailUiState> = combine(
        repository.observeTicket(ticketId),
        repository.observeComments(ticketId),
        repository.observeHistory(ticketId),
        dueEstimate
    ) { ticket, comments, history, estimate ->
        DetailUiState(ticket, comments, history, estimate)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val _message = MutableStateFlow<DetailMessage?>(null)
    val message: StateFlow<DetailMessage?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            _user.value = authRepository.session.first()?.user
            repository.refreshDetail(ticketId)
        }
        viewModelScope.launch { loadDueEstimate() }
    }

    /** Deadline = SLA business days after creation, skipping weekends and Chilean public holidays. */
    private suspend fun loadDueEstimate() {
        val ticket = repository.observeTicket(ticketId).filterNotNull().first()
        val start = runCatching { LocalDate.parse(ticket.createdAt.take(10)) }.getOrNull() ?: return
        val results = listOf(start.year, start.year + 1).map { holidayRepository.holidaysOf(it) }
        val holidays = if (results.all { it.isSuccess }) results.flatMap { it.getOrThrow() } else null
        dueEstimate.value = DueCalculator.estimate(start, ticket.priority, holidays)
    }

    fun changeStatus(newStatus: Status) {
        val ticket = state.value.ticket ?: return
        val author = _user.value?.name ?: return
        if (ticket.status == newStatus) return
        viewModelScope.launch {
            repository.changeStatus(ticket, newStatus, author).report()
        }
    }

    fun sendComment(text: String) {
        val clean = text.trim()
        val author = _user.value?.name ?: return
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addComment(ticketId, author, clean).report()
        }
    }

    fun deleteTicket() {
        viewModelScope.launch {
            repository.deleteTicket(ticketId).fold(
                onSuccess = { _deleted.value = true },
                onFailure = {
                    _message.value = if (it is HttpException && it.code() == 403) DetailMessage.FORBIDDEN else DetailMessage.ERROR
                }
            )
        }
    }

    fun onMessageShown() {
        _message.value = null
    }

    private fun Result<SaveResult>.report() {
        _message.value = fold(
            onSuccess = { if (it == SaveResult.SYNCED) DetailMessage.SAVED else DetailMessage.QUEUED },
            onFailure = { if (it is HttpException && it.code() == 403) DetailMessage.FORBIDDEN else DetailMessage.ERROR }
        )
    }
}