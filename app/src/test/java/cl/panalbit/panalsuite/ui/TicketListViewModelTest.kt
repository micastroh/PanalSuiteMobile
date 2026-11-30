package cl.panalbit.panalsuite.ui

import cl.panalbit.panalsuite.data.local.Session
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.testutil.MainDispatcherRule
import cl.panalbit.panalsuite.testutil.TestData
import cl.panalbit.panalsuite.ui.common.UiState
import cl.panalbit.panalsuite.ui.tickets.TicketListViewModel
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TicketListViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>()
    private val authRepository = mockk<AuthRepository>()

    private val first = TestData.ticket("T-001", Status.NEW, description = "Caja sin conexión", branch = "Farmacia Centro")
    private val second = TestData.ticket("T-002", Status.RESOLVED, description = "Error de rendición", branch = "Tienda Alameda")
    private val tickets = MutableStateFlow<List<Ticket>>(listOf(first, second))
    private val pending = MutableStateFlow(0)

    private fun createViewModel(refresh: Result<Unit> = Result.success(Unit)): TicketListViewModel {
        every { repository.observeTickets() } returns tickets
        every { repository.observePendingCount() } returns pending
        coEvery { repository.refreshTickets() } returns refresh
        every { authRepository.session } returns flowOf(Session("token", TestData.requester))
        return TicketListViewModel(repository, authRepository)
    }

    @Test fun listsAllTicketsAfterRefresh() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value as UiState.Success
        assertEquals(listOf(first, second), state.data)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test fun statusFilterKeepsOnlyMatchingTickets() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.setStatusFilter(Status.RESOLVED)

        assertEquals(listOf(second), (viewModel.uiState.value as UiState.Success).data)
        assertEquals(Status.RESOLVED, viewModel.statusFilter.value)
    }

    @Test fun searchMatchesDescriptionAndBranchIgnoringCase() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.setQuery("alameda")
        assertEquals(listOf(second), (viewModel.uiState.value as UiState.Success).data)

        viewModel.setQuery("SIN CONEXIÓN")
        assertEquals(listOf(first), (viewModel.uiState.value as UiState.Success).data)

        viewModel.setQuery("  ")
        assertEquals(2, (viewModel.uiState.value as UiState.Success).data.size)
    }

    @Test fun offlineWithoutCacheShowsErrorAndOfflineBanner() = runTest {
        tickets.value = emptyList()
        val viewModel = createViewModel(Result.failure(IOException("offline")))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.syncInfo.collect {} }

        val state = viewModel.uiState.value as UiState.Error
        assertEquals("Sin conexión y sin datos guardados", state.message)
        assertTrue(viewModel.syncInfo.value.isOffline)
        assertTrue(viewModel.syncInfo.value.visible)
    }

    @Test fun expiredSessionShowsSpecificMessage() = runTest {
        tickets.value = emptyList()
        val viewModel = createViewModel(Result.failure(TestData.httpException(401)))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value as UiState.Error
        assertEquals("Tu sesión expiró. Inicia sesión nuevamente", state.message)
    }

    @Test fun pendingChangesMakeTheSyncBannerVisible() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.syncInfo.collect {} }

        pending.value = 3

        assertEquals(3, viewModel.syncInfo.value.pendingChanges)
        assertTrue(viewModel.syncInfo.value.visible)
    }

    @Test fun exposesTheLoggedUser() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.user.collect {} }

        assertEquals(TestData.requester, viewModel.user.value)
    }

    @Test fun logoutClearsTheSessionAndNotifies() = runTest {
        val viewModel = createViewModel()
        coEvery { authRepository.logout() } just Runs
        var done = false

        viewModel.logout { done = true }

        coVerify { authRepository.logout() }
        assertTrue(done)
    }
}
