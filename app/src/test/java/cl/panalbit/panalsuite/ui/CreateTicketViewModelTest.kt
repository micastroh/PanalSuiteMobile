package cl.panalbit.panalsuite.ui

import cl.panalbit.panalsuite.data.local.Session
import cl.panalbit.panalsuite.data.remote.CreateTicketRequest
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.testutil.MainDispatcherRule
import cl.panalbit.panalsuite.testutil.TestData
import cl.panalbit.panalsuite.ui.tickets.CreateError
import cl.panalbit.panalsuite.ui.tickets.CreateTicketViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreateTicketViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>()
    private val authRepository = mockk<AuthRepository>()

    private fun createViewModel(session: Session? = Session("token", TestData.requester)): CreateTicketViewModel {
        every { authRepository.session } returns flowOf(session)
        return CreateTicketViewModel(repository, authRepository)
    }

    @Test fun emptyFieldsShowErrorAndDoNotCallTheServer() {
        val viewModel = createViewModel()

        viewModel.create("Mesa de ayuda", "", "Centro", Priority.HIGH, "Sin red")

        assertEquals(CreateError.EMPTY_FIELDS, viewModel.state.value.error)
        coVerify(exactly = 0) { repository.createTicket(any()) }
    }

    @Test fun createdTicketSendsTrimmedDataUserAndCoordinates() {
        val request = slot<CreateTicketRequest>()
        coEvery { repository.createTicket(capture(request)) } returns Result.success(TestData.ticket())
        val viewModel = createViewModel()

        viewModel.create("  Mesa de ayuda ", " Falla ", " Centro ", Priority.CRITICAL, " Sin red ", -33.45, -70.66)

        assertTrue(viewModel.state.value.created)
        assertFalse(viewModel.state.value.isLoading)
        with(request.captured) {
            assertEquals("Mesa de ayuda", flowType)
            assertEquals("Falla", category)
            assertEquals("Centro", branch)
            assertEquals("Sin red", description)
            assertEquals(Priority.CRITICAL, priority)
            assertEquals(TestData.requester.id, requesterId)
            assertEquals(-33.45, latitude)
            assertEquals(-70.66, longitude)
        }
    }

    @Test fun forbiddenResponseIsReported() {
        coEvery { repository.createTicket(any()) } returns Result.failure(TestData.httpException(403))
        val viewModel = createViewModel()

        viewModel.create("Mesa", "Falla", "Centro", Priority.LOW, "Sin red")

        assertEquals(CreateError.FORBIDDEN, viewModel.state.value.error)
    }

    @Test fun networkFailureIsReported() {
        coEvery { repository.createTicket(any()) } returns Result.failure(IOException("offline"))
        val viewModel = createViewModel()

        viewModel.create("Mesa", "Falla", "Centro", Priority.LOW, "Sin red")

        assertEquals(CreateError.NETWORK, viewModel.state.value.error)
    }

    @Test fun unexpectedFailureIsReported() {
        coEvery { repository.createTicket(any()) } returns Result.failure(IllegalStateException("boom"))
        val viewModel = createViewModel()

        viewModel.create("Mesa", "Falla", "Centro", Priority.LOW, "Sin red")

        assertEquals(CreateError.UNKNOWN, viewModel.state.value.error)
    }

    @Test fun withoutSessionNothingIsSent() {
        val viewModel = createViewModel(session = null)

        viewModel.create("Mesa", "Falla", "Centro", Priority.LOW, "Sin red")

        coVerify(exactly = 0) { repository.createTicket(any()) }
    }
}
