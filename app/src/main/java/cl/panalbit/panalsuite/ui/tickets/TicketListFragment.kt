package cl.panalbit.panalsuite.ui.tickets

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentTicketListBinding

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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTicketListBinding.bind(view)

        binding.rv.layoutManager = LinearLayoutManager(requireContext())
        binding.rv.adapter = adapter
        binding.swipe.setOnRefreshListener { viewModel.refresh() }
        binding.fabNew.setOnClickListener {
            findNavController().navigate(R.id.action_ticketList_to_create)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rv.adapter = null
        _binding = null
    }
}