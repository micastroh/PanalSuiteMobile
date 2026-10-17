package cl.panalbit.panalsuite.ui.tickets

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentCreateTicketBinding
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.ui.common.label

class CreateTicketFragment : Fragment(R.layout.fragment_create_ticket) {

    private var _binding: FragmentCreateTicketBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CreateTicketViewModel by viewModels {
        viewModelFactory {
            initializer {
                CreateTicketViewModel(appContainer.ticketRepository, appContainer.authRepository)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCreateTicketBinding.bind(view)

        val priorities = Priority.entries
        binding.spPriority.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            priorities.map { it.label() }
        )
        binding.spPriority.setSelection(priorities.indexOf(Priority.MEDIUM))

        binding.btnCreate.setOnClickListener {
            viewModel.create(
                flow = binding.etFlow.text?.toString().orEmpty(),
                category = binding.etCategory.text?.toString().orEmpty(),
                branch = binding.etBranch.text?.toString().orEmpty(),
                priority = priorities[binding.spPriority.selectedItemPosition],
                description = binding.etDescription.text?.toString().orEmpty()
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

