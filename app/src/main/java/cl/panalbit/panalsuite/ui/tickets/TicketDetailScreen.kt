package cl.panalbit.panalsuite.ui.tickets

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.panalbit.panalsuite.AppContainer
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.domain.DueEstimate
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.ui.common.Pill
import cl.panalbit.panalsuite.ui.common.color
import cl.panalbit.panalsuite.ui.common.label
import cl.panalbit.panalsuite.ui.common.toDisplayDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailScreen(container: AppContainer, ticketId: String, onBack: () -> Unit) {
    val viewModel: TicketDetailViewModel = viewModel(
        key = "detail-$ticketId",
        factory = viewModelFactory {
            initializer {
                TicketDetailViewModel(
                    container.ticketRepository,
                    container.authRepository,
                    container.holidayRepository,
                    ticketId
                )
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showStatusDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var comment by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(deleted) { if (deleted) onBack() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(context.getString(it.stringRes()))
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ticketId) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (user?.let { Permissions.canDelete(it.role) } == true && state.ticket != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val ticket = state.ticket
        if (ticket == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TicketSummary(ticket, state.due)

                val role = user?.role
                if (role != null && Permissions.canResolve(role)) {
                    Button(onClick = { showStatusDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_change_status))
                    }
                }

                SectionTitle(stringResource(R.string.title_comments))
                if (state.comments.isEmpty()) {
                    Text(stringResource(R.string.no_comments), style = MaterialTheme.typography.bodyMedium)
                } else {
                    state.comments.forEach {
                        Column {
                            Text(
                                text = "${it.author} · ${it.createdAt.toDisplayDate()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(it.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (role != null && Permissions.canComment(role)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { comment = it.take(MAX_COMMENT_LENGTH) },
                            label = { Text(stringResource(R.string.hint_comment)) },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                viewModel.sendComment(comment)
                                comment = ""
                            },
                            enabled = comment.isNotBlank()
                        ) { Text(stringResource(R.string.action_send)) }
                    }
                }

                SectionTitle(stringResource(R.string.title_history))
                if (state.history.isEmpty()) {
                    Text(stringResource(R.string.no_history), style = MaterialTheme.typography.bodyMedium)
                } else {
                    state.history.forEach {
                        Text(
                            text = "${it.createdAt.toDisplayDate()} · ${it.author}: ${it.action}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text(stringResource(R.string.title_change_status)) },
            text = {
                Column {
                    Status.entries.forEach { status ->
                        TextButton(
                            onClick = {
                                viewModel.changeStatus(status)
                                showStatusDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(status.label()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showStatusDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.title_delete_ticket)) },
            text = { Text(stringResource(R.string.msg_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteTicket()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

private const val MAX_COMMENT_LENGTH = 500

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun TicketSummary(ticket: Ticket, due: DueEstimate?) {
    val context = LocalContext.current
    val isOpen = ticket.status != Status.RESOLVED && ticket.status != Status.CLOSED

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(ticket.status.label(), ticket.status.color())
        Pill(ticket.priority.label(), ticket.priority.color())
    }
    Text("${ticket.id} · ${ticket.flowType}", style = MaterialTheme.typography.titleLarge)
    Text(ticket.description, style = MaterialTheme.typography.bodyLarge)
    Text(
        text = "${ticket.branch} · ${ticket.category}\n" +
            "Equipo: ${ticket.resolverTeam} · Responsable: ${ticket.assigneeId ?: "Sin asignar"}\n" +
            "Creada: ${ticket.createdAt.toDisplayDate()} · Actualizada: ${ticket.updatedAt.toDisplayDate()}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary
    )

    // External API (Nager.Date): estimated deadline that skips weekends and holidays
    AnimatedVisibility(visible = due != null && isOpen) {
        if (due != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    text = dueText(due),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    // Native resources: GPS coordinates + map app
    val lat = ticket.latitude
    val lon = ticket.longitude
    if (lat != null && lon != null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.label_location, lat, lon),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { openMap(context, lat, lon, ticket.branch) }) {
                Text(stringResource(R.string.action_see_map))
            }
        }
    }
}

@Composable
private fun dueText(due: DueEstimate): String {
    val formatter = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-CL"))
    val lines = mutableListOf(stringResource(R.string.due_estimate, due.dueDate.format(formatter), due.slaDays))
    when {
        !due.holidaysAvailable -> lines += stringResource(R.string.due_holidays_unavailable)
        due.skippedHolidays.isNotEmpty() ->
            lines += stringResource(R.string.due_holidays_skipped, due.skippedHolidays.joinToString { it.name })
    }
    return lines.joinToString("\n")
}

private fun openMap(context: Context, lat: Double, lon: Double, label: String) {
    val geo = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})")
    val web = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, geo))
    } catch (e: ActivityNotFoundException) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, web)) }
    }
}

private fun DetailMessage.stringRes(): Int = when (this) {
    DetailMessage.SAVED -> R.string.msg_saved
    DetailMessage.QUEUED -> R.string.msg_queued
    DetailMessage.FORBIDDEN -> R.string.msg_forbidden
    DetailMessage.ERROR -> R.string.msg_error
}
