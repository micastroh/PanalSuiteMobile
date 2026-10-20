package cl.panalbit.panalsuite.ui.tickets

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentTicketListBinding
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.ui.common.UiState
import cl.panalbit.panalsuite.ui.common.label
import com.google.android.material.chip.Chip
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TicketListFragment : Fragment(R.layout.fragment_ticket_list) {

    private var _binding: FragmentTicketListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TicketListViewModel by viewModels {
        viewModelFactory {
            initializer { TicketListViewModel(appContainer.ticketRepository) }
        }
    }

    private val adapter = TicketAdapter { ticket ->
        findNavController().navigate(
            R.id.action_ticketList_to_detail,
            bundleOf("ticketId" to ticket.id)
        )
    }

    private val chipStatus = mutableMapOf<Int, Status?>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTicketListBinding.bind(view)

        binding.rv.layoutManager = LinearLayoutManager(requireContext())
        binding.rv.adapter = adapter
        binding.swipe.setOnRefreshListener { viewModel.refresh() }
        binding.etSearch.doAfterTextChanged { viewModel.setQuery(it.toString()) }
        binding.fabNew.setOnClickListener {
            findNavController().navigate(R.id.action_ticketList_to_create)
        }
        binding.btnLogout.setOnClickListener {
            android.util.Log.d("Logout", "click recibido")
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    appContainer.authRepository.logout()
                    android.util.Log.d("Logout", "logout terminado")
                } catch (e: Exception) {
                    android.util.Log.e("Logout", "error al cerrar sesión", e)
                }
                findNavController().navigate(R.id.action_ticketList_to_login)
            }
        }

        setupFilterChips()
        showSessionInfo()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { render(it) } }
                launch { viewModel.isRefreshing.collect { binding.swipe.isRefreshing = it } }
                launch { viewModel.syncInfo.collect { renderSync(it) } }
            }
        }
    }

    private fun setupFilterChips() {
        val options: List<Pair<String, Status?>> =
            listOf(getString(R.string.filter_all) to null) + Status.entries.map { it.label() to it }

        options.forEach { (text, status) ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                this.text = text
                isCheckable = true
            }
            chipStatus[chip.id] = status
            binding.chipGroup.addView(chip)
            if (status == viewModel.statusFilter.value) chip.isChecked = true
        }
        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            viewModel.setStatusFilter(chipStatus[id])
        }
    }

    /** Muestra el usuario y habilita acciones según su rol. */
    private fun showSessionInfo() {
        viewLifecycleOwner.lifecycleScope.launch {
            val user = appContainer.authRepository.session.first()?.user ?: return@launch
            binding.tvUser.text = "${user.name} · ${user.role.name.lowercase().replaceFirstChar { it.uppercase() }}"
            binding.fabNew.isVisible = Permissions.canCreate(user.role)
        }
    }

    private fun render(state: UiState<List<cl.panalbit.panalsuite.domain.Ticket>>) = with(binding) {
        progress.isVisible = state is UiState.Loading
        when (state) {
            is UiState.Loading -> tvMessage.isVisible = false
            is UiState.Error -> {
                tvMessage.text = state.message
                tvMessage.isVisible = true
                adapter.submitList(emptyList())
            }
            is UiState.Success -> {
                adapter.submitList(state.data)
                tvMessage.text = getString(R.string.empty_tickets)
                tvMessage.isVisible = state.data.isEmpty()
            }
        }
    }

    private fun renderSync(info: SyncInfo) = with(binding) {
        tvSync.isVisible = info.visible
        tvSync.text = when {
            info.pendingChanges > 0 -> getString(R.string.sync_pending, info.pendingChanges)
            else -> getString(R.string.sync_offline)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rv.adapter = null
        _binding = null
    }
}
