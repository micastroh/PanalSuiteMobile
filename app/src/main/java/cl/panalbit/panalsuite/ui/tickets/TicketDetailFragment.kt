package cl.panalbit.panalsuite.ui.tickets

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentTicketDetailBinding
import cl.panalbit.panalsuite.domain.DueEstimate
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.ui.common.colorRes
import cl.panalbit.panalsuite.ui.common.label
import cl.panalbit.panalsuite.ui.common.toDisplayDate
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

class TicketDetailFragment : Fragment(R.layout.fragment_ticket_detail) {

    private var _binding: FragmentTicketDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TicketDetailViewModel by viewModels {
        viewModelFactory {
            initializer {
                TicketDetailViewModel(
                    appContainer.ticketRepository,
                    appContainer.authRepository,
                    appContainer.holidayRepository,
                    requireArguments().getString("ticketId").orEmpty()
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTicketDetailBinding.bind(view)

        binding.btnStatus.setOnClickListener { showStatusDialog() }
        binding.btnSend.setOnClickListener {
            viewModel.sendComment(binding.etComment.text?.toString().orEmpty())
            binding.etComment.text?.clear()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch { viewModel.user.collect { applyRole(it) } }
                launch { viewModel.message.collect { showMessage(it) } }
            }
        }
    }

    private fun render(state: DetailUiState) = with(binding) {
        val ticket = state.ticket ?: return@with
        val context = requireContext()

        tvId.text = "${ticket.id} · ${ticket.flowType}"
        tvDescription.text = ticket.description
        tvMeta.text = "${ticket.branch} · ${ticket.category}\n" +
                "Equipo: ${ticket.resolverTeam} · Responsable: ${ticket.assigneeId ?: "Sin asignar"}\n" +
                "Creada: ${ticket.createdAt.toDisplayDate()} · Actualizada: ${ticket.updatedAt.toDisplayDate()}"

        val due = state.due
        val isOpen = ticket.status != Status.RESOLVED && ticket.status != Status.CLOSED
        tvDue.isVisible = due != null && isOpen
        if (due != null) tvDue.text = buildDueText(due)

        tvStatus.text = ticket.status.label()
        tvStatus.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, ticket.status.colorRes()))
        tvPriority.text = ticket.priority.label()
        tvPriority.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, ticket.priority.colorRes()))

        tvComments.text = if (state.comments.isEmpty()) {
            getString(R.string.no_comments)
        } else {
            state.comments.joinToString("\n\n") { "${it.author} · ${it.createdAt.toDisplayDate()}\n${it.text}" }
        }
        tvHistory.text = if (state.history.isEmpty()) {
            getString(R.string.no_history)
        } else {
            state.history.joinToString("\n") { "${it.createdAt.toDisplayDate()} · ${it.author}: ${it.action}" }
        }
    }

    private fun buildDueText(due: DueEstimate): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-CL"))
        val lines = mutableListOf(getString(R.string.due_estimate, due.dueDate.format(formatter), due.slaDays))
        when {
            !due.holidaysAvailable -> lines += getString(R.string.due_holidays_unavailable)
            due.skippedHolidays.isNotEmpty() ->
                lines += getString(R.string.due_holidays_skipped, due.skippedHolidays.joinToString { it.name })
        }
        return lines.joinToString("\n")
    }

    /** Control de acceso por rol: solo se muestran las acciones permitidas. */
    private fun applyRole(user: cl.panalbit.panalsuite.domain.User?) {
        binding.btnStatus.isVisible = user != null && Permissions.canResolve(user.role)
        binding.commentBox.isVisible = user != null && Permissions.canComment(user.role)
    }

    private fun showStatusDialog() {
        val statuses = Status.entries
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.title_change_status)
            .setItems(statuses.map { it.label() }.toTypedArray()) { _, index ->
                viewModel.changeStatus(statuses[index])
            }
            .show()
    }

    private fun showMessage(message: DetailMessage?) {
        message ?: return
        val text = when (message) {
            DetailMessage.SAVED -> R.string.msg_saved
            DetailMessage.QUEUED -> R.string.msg_queued
            DetailMessage.FORBIDDEN -> R.string.msg_forbidden
            DetailMessage.ERROR -> R.string.msg_error
        }
        Snackbar.make(binding.root, text, Snackbar.LENGTH_SHORT).show()
        viewModel.onMessageShown()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
