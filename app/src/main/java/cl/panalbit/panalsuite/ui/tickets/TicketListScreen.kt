package cl.panalbit.panalsuite.ui.tickets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.panalbit.panalsuite.AppContainer
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.ui.common.Pill
import cl.panalbit.panalsuite.ui.common.UiState
import cl.panalbit.panalsuite.ui.common.color
import cl.panalbit.panalsuite.ui.common.label
import cl.panalbit.panalsuite.ui.common.toDisplayDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketListScreen(
    container: AppContainer,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val viewModel: TicketListViewModel = viewModel(
        factory = viewModelFactory {
            initializer { TicketListViewModel(container.ticketRepository, container.authRepository) }
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sync by viewModel.syncInfo.collectAsStateWithLifecycle()
    val refreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val filter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.title_tickets))
                        user?.let {
                            Text(
                                text = "${it.name} · ${it.role.name.lowercase().replaceFirstChar { c -> c.uppercase() }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.logout(onLoggedOut) }) {
                        Text(stringResource(R.string.action_logout))
                    }
                }
            )
        },
        floatingActionButton = {
            if (user?.let { Permissions.canCreate(it.role) } == true) {
                ExtendedFloatingActionButton(
                    onClick = onCreate,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.action_new_ticket)) }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                label = { Text(stringResource(R.string.hint_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter == null,
                        onClick = { viewModel.setStatusFilter(null) },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                }
                items(Status.entries) { status ->
                    FilterChip(
                        selected = filter == status,
                        onClick = { viewModel.setStatusFilter(status) },
                        label = { Text(status.label()) }
                    )
                }
            }
            AnimatedVisibility(visible = sync.visible) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (sync.pendingChanges > 0) {
                            stringResource(R.string.sync_pending, sync.pendingChanges)
                        } else {
                            stringResource(R.string.sync_offline)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                TicketListContent(uiState, onOpen)
            }
        }
    }
}

@Composable
private fun TicketListContent(state: UiState<List<Ticket>>, onOpen: (String) -> Unit) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> CenteredMessage(state.message)
        is UiState.Success -> if (state.data.isEmpty()) {
            CenteredMessage(stringResource(R.string.empty_tickets))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.data, key = { it.id }) { ticket ->
                    TicketCard(ticket, onClick = { onOpen(ticket.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

/** Scrollable so pull-to-refresh also works when there is nothing to list. */
@Composable
private fun CenteredMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(32.dp))
    }
}

@Composable
private fun TicketCard(ticket: Ticket, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(ticket.priority.color())
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ticket.id,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(ticket.priority.label(), ticket.priority.color())
                    Spacer(Modifier.width(6.dp))
                    Pill(ticket.status.label(), ticket.status.color())
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = ticket.description,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${ticket.branch} · ${ticket.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = ticket.updatedAt.toDisplayDate(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
