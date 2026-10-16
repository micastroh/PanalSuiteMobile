package cl.panalbit.panalsuite.ui.tickets

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentTicketDetailBinding

class TicketDetailFragment : Fragment(R.layout.fragment_ticket_detail) {

    private var _binding: FragmentTicketDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TicketDetailViewModel by viewModels {
        viewModelFactory {
            initializer {
                TicketDetailViewModel(
                    appContainer.ticketRepository,
                    appContainer.authRepository,
                    requireArguments().getString("ticketId").orEmpty()
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTicketDetailBinding.bind(view)

        binding.btnSend.setOnClickListener {
            viewModel.sendComment(binding.etComment.text?.toString().orEmpty())
            binding.etComment.text?.clear()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}