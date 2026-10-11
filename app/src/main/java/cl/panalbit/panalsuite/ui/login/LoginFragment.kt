package cl.panalbit.panalsuite.ui.login

import android.os.Bundle
import android.text.InputFilter
import android.view.View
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
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.appContainer
import cl.panalbit.panalsuite.databinding.FragmentLoginBinding
import cl.panalbit.panalsuite.domain.FieldError
import cl.panalbit.panalsuite.domain.Validators
import kotlinx.coroutines.launch

class LoginFragment : Fragment(R.layout.fragment_login) {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels {
        viewModelFactory {
            initializer { LoginViewModel(appContainer.authRepository) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentLoginBinding.bind(view)

        // Whitelist: the user can only type allowed characters
        binding.etEmail.filters = arrayOf(
            InputFilter { source, _, _, _, _, _ -> Validators.filterEmail(source.toString()) },
            InputFilter.LengthFilter(Validators.MAX_EMAIL_LENGTH)
        )
        binding.etPassword.filters = arrayOf(
            InputFilter { source, _, _, _, _, _ -> Validators.filterPassword(source.toString()) },
            InputFilter.LengthFilter(Validators.MAX_PASSWORD_LENGTH)
        )

        binding.etEmail.doAfterTextChanged { viewModel.onEmailChanged(it.toString()) }
        binding.etPassword.doAfterTextChanged { viewModel.onPasswordChanged(it.toString()) }
        binding.btnLogin.setOnClickListener { viewModel.login() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }
    }

    private fun render(state: LoginUiState) = with(binding) {
        tilEmail.error = state.emailError?.let { fieldMessage(it) }
        tilPassword.error = state.passwordError?.let { fieldMessage(it) }
        tvError.text = state.error?.let { loginErrorMessage(it) }
        tvError.isVisible = state.error != null
        progress.isVisible = state.isLoading
        btnLogin.isEnabled = !state.isLoading

        if (state.loggedUser != null) {
            viewModel.onLoginHandled()
            findNavController().navigate(R.id.action_login_to_ticketList)
        }
    }

    private fun fieldMessage(error: FieldError) = when (error) {
        FieldError.EMPTY -> getString(R.string.error_required)
        FieldError.INVALID_EMAIL -> getString(R.string.error_invalid_email)
        FieldError.TOO_SHORT -> getString(R.string.error_password_short)
    }

    private fun loginErrorMessage(error: LoginError) = when (error) {
        LoginError.INVALID_CREDENTIALS -> getString(R.string.error_credentials)
        LoginError.NETWORK -> getString(R.string.error_network)
        LoginError.UNKNOWN -> getString(R.string.error_unknown)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
