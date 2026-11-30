package cl.panalbit.panalsuite.ui.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.domain.User
import cl.panalbit.panalsuite.ui.common.UiState
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class SyncInfo(val isOffline: Boolean, val pendingChanges: Int) {
    val visible: Boolean get() = isOffline || pendingChanges > 0
}

class TicketListViewModel(
    private val repository: TicketRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _statusFilter = MutableStateFlow<Status?>(null)
    private val _query = MutableStateFlow("")
    private val _hasLoaded = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val _isOffline = MutableStateFlow(false)
    private val _isRefreshing = MutableStateFlow(false)

    val statusFilter: StateFlow<Status?> = _statusFilter.asStateFlow()
    val query: StateFlow<String> = _query.asStateFlow()
    val user: StateFlow<User?> = authRepository.session
        .map { it?.user }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val uiState: StateFlow<UiState<List<Ticket>>> = combine(
        repository.observeTickets(), _statusFilter, _query, _hasLoaded, _error
    ) { tickets, status, query, hasLoaded, error ->
        buildState(tickets, status, query, hasLoaded, error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val syncInfo: StateFlow<SyncInfo> = combine(
        _isOffline, repository.observePendingCount()
    ) { offline, pending ->
        SyncInfo(offline, pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncInfo(false, 0))

    init {
        refresh()
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshTickets()
                .onSuccess {
                    _error.value = null
                    _isOffline.value = false
                }
                .onFailure { e ->
                    _isOffline.value = e is IOException
                    _error.value = errorMessage(e)
                }
            _hasLoaded.value = true
            _isRefreshing.value = false
        }
    }

    fun setStatusFilter(status: Status?) {
        _statusFilter.value = status
    }

    fun setQuery(query: String) {
        _query.value = query
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }

    private fun buildState(
        tickets: List<Ticket>,
        status: Status?,
        query: String,
        hasLoaded: Boolean,
        error: String?
    ): UiState<List<Ticket>> = when {
        tickets.isEmpty() && !hasLoaded -> UiState.Loading
        tickets.isEmpty() && error != null -> UiState.Error(error)
        else -> UiState.Success(tickets.applyFilters(status, query))
    }

    private fun List<Ticket>.applyFilters(status: Status?, query: String): List<Ticket> {
        val text = query.trim()
        return filter { ticket ->
            val matchesStatus = status == null || ticket.status == status
            val matchesText = text.isEmpty() || listOf(
                ticket.id, ticket.branch, ticket.category, ticket.description
            ).any { it.contains(text, ignoreCase = true) }
            matchesStatus && matchesText
        }
    }

    private fun errorMessage(e: Throwable): String = when {
        e is IOException -> "Sin conexión y sin datos guardados"
        e is HttpException && e.code() == 401 -> "Tu sesión expiró. Inicia sesión nuevamente"
        else -> "No se pudieron cargar las solicitudes"
    }
}