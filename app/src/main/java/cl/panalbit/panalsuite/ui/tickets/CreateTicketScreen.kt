package cl.panalbit.panalsuite.ui.tickets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.ui.common.LocationHelper
import cl.panalbit.panalsuite.ui.common.label

private const val MAX_DESCRIPTION_LENGTH = 500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTicketScreen(container: AppContainer, onBack: () -> Unit) {
    val viewModel: CreateTicketViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CreateTicketViewModel(container.ticketRepository, container.authRepository) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var flow by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var branch by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf(Priority.MEDIUM) }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var locationError by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.created) { if (state.created) onBack() }

    val captureLocation: () -> Unit = {
        val location = LocationHelper.lastKnown(context)
        if (location != null) {
            latitude = location.latitude
            longitude = location.longitude
            locationError = null
        } else {
            locationError = R.string.msg_location_unavailable
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) captureLocation() else locationError = R.string.msg_location_denied
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_create)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = flow,
                onValueChange = { flow = it.take(60) },
                label = { Text(stringResource(R.string.hint_flow)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it.take(60) },
                label = { Text(stringResource(R.string.hint_category)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = branch,
                onValueChange = { branch = it.take(60) },
                label = { Text(stringResource(R.string.hint_branch)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.hint_priority), style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Priority.entries.forEach { option ->
                    FilterChip(
                        selected = priority == option,
                        onClick = { priority = option },
                        label = { Text(option.label()) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(MAX_DESCRIPTION_LENGTH) },
                label = { Text(stringResource(R.string.hint_description)) },
                supportingText = { Text("${description.length}/$MAX_DESCRIPTION_LENGTH") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Native resource: device location
            OutlinedButton(
                onClick = {
                    if (LocationHelper.hasPermission(context)) captureLocation()
                    else permissionLauncher.launch(LocationHelper.PERMISSIONS)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.action_use_location)) }
            val lat = latitude
            val lon = longitude
            if (lat != null && lon != null) {
                Text(stringResource(R.string.label_location, lat, lon), style = MaterialTheme.typography.bodyMedium)
            }
            locationError?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            AnimatedVisibility(visible = state.error != null) {
                Text(
                    text = createErrorMessage(state.error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    viewModel.create(flow, category, branch, priority, description, latitude, longitude)
                },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                    Text(stringResource(R.string.action_create))
                }
            }
        }
    }
}

@Composable
private fun createErrorMessage(error: CreateError?): String = when (error) {
    CreateError.EMPTY_FIELDS -> stringResource(R.string.error_empty_fields)
    CreateError.NETWORK -> stringResource(R.string.error_network)
    CreateError.FORBIDDEN -> stringResource(R.string.msg_forbidden)
    CreateError.UNKNOWN -> stringResource(R.string.error_unknown)
    null -> ""
}
