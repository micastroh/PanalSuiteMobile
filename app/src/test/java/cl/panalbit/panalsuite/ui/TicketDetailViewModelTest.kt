package cl.panalbit.panalsuite.ui

import cl.panalbit.panalsuite.data.local.Session
import cl.panalbit.panalsuite.data.repository.AuthRepository
import cl.panalbit.panalsuite.data.repository.HolidayRepository
import cl.panalbit.panalsuite.data.repository.SaveResult
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.Holiday
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.testutil.MainDispatcherRule
import cl.panalbit.panalsuite.testutil.TestData
import cl.panalbit.panalsuite.ui.tickets.DetailMessage
import cl.panalbit.panalsuite.ui.tickets.TicketDetailViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TicketDetailViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>()
    private val authRepository = mockk<AuthRepository>()
    private val holidayRepository = mockk<HolidayRepository>()

    // 2026-10-02 is a Friday; HIGH priority = 2 business days
    private val ticket = TestData.ticket("T-001", Status.NEW, createdAt = "2026-10-02T09:00")
    private val ticketFlow = MutableStateFlow<Ticket?>(ticket)
    private val holiday = Holiday(LocalDate.of(2026, 10, 5), "Feriado de prueba")

    private fun createViewModel(
        holidays: Result<List<Holiday>> = Result.success(listOf(holiday))
    ): TicketDetailViewModel {
        every { repository.observeTicket("T-001") } returns ticketFlow
        every { repository.observeComments("T-001") } returns MutableStateFlow<List<Comment>>(emptyList())
        every { repository.observeHistory("T-001") } returns MutableStateFlow<List<HistoryEntry>>(emptyList())
        coEvery { repository.refreshDetail("T-001") } returns Result.success(Unit)
        every { authRepository.session } returns flowOf(Session("token", TestData.supervisor))
        coEvery { holidayRepository.holidaysOf(any()) } returns holidays
        return TicketDetailViewModel(repository, authRepository, holidayRepository, "T-001")
    }

    private fun TestScope.observe(viewModel: TicketDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
    }

    @Test fun exposesTheTicketAndLoadsTheUser() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)

        assertEquals(ticket, viewModel.state.value.ticket)
        assertEquals(TestData.supervisor, viewModel.user.value)
        coVerify { repository.refreshDetail("T-001") }
    }

    @Test fun dueDateSkipsWeekendAndHolidayFromTheExternalApi() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)

        val due = viewModel.state.value.due!!
        assertEquals(LocalDate.of(2026, 10, 7), due.dueDate)
        assertEquals(2, due.slaDays)
        assertTrue(due.holidaysAvailable)
        assertEquals(listOf("Feriado de prueba"), due.skippedHolidays.map { it.name })
    }

    @Test fun dueDateStillWorksWhenTheExternalApiFails() = runTest {
        val viewModel = createViewModel(Result.failure(IOException("offline")))
        observe(viewModel)

        val due = viewModel.state.value.due!!
        assertFalse(due.holidaysAvailable)
        assertEquals(LocalDate.of(2026, 10, 6), due.dueDate)
    }

    @Test fun changeStatusUsesTheLoggedUserAsAuthor() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.success(SaveResult.SYNCED)

        viewModel.changeStatus(Status.RESOLVED)

        coVerify { repository.changeStatus(ticket, Status.RESOLVED, TestData.supervisor.name) }
        assertEquals(DetailMessage.SAVED, viewModel.message.value)
    }

    @Test fun changeToTheSameStatusIsIgnored() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)

        viewModel.changeStatus(Status.NEW)

        coVerify(exactly = 0) { repository.changeStatus(any(), any(), any()) }
    }

    @Test fun offlineChangeIsReportedAsQueued() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.success(SaveResult.QUEUED)

        viewModel.changeStatus(Status.IN_PROGRESS)

        assertEquals(DetailMessage.QUEUED, viewModel.message.value)
    }

    @Test fun forbiddenChangeIsReported() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.failure(TestData.httpException(403))

        viewModel.changeStatus(Status.CLOSED)

        assertEquals(DetailMessage.FORBIDDEN, viewModel.message.value)
    }

    @Test fun otherFailuresAreReportedAsError() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.failure(TestData.httpException(500))

        viewModel.changeStatus(Status.CLOSED)

        assertEquals(DetailMessage.ERROR, viewModel.message.value)
    }

    @Test fun commentIsTrimmedBeforeSending() = runTest {
        val viewModel = createViewModel()
        coEvery { repository.addComment(any(), any(), any()) } returns Result.success(SaveResult.SYNCED)

        viewModel.sendComment("  Revisando el router  ")

        coVerify { repository.addComment("T-001", TestData.supervisor.name, "Revisando el router") }
    }

    @Test fun blankCommentIsIgnored() = runTest {
        val viewModel = createViewModel()

        viewModel.sendComment("   ")

        coVerify(exactly = 0) { repository.addComment(any(), any(), any()) }
    }

    @Test fun messageCanBeDismissed() = runTest {
        val viewModel = createViewModel()
        observe(viewModel)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.success(SaveResult.SYNCED)
        viewModel.changeStatus(Status.RESOLVED)

        viewModel.onMessageShown()

        assertNull(viewModel.message.value)
    }

    @Test fun deleteMarksTheTicketAsDeleted() = runTest {
        val viewModel = createViewModel()
        coEvery { repository.deleteTicket("T-001") } returns Result.success(Unit)

        viewModel.deleteTicket()

        assertTrue(viewModel.deleted.value)
    }

    @Test fun forbiddenDeleteShowsMessageAndKeepsTheTicket() = runTest {
        val viewModel = createViewModel()
        coEvery { repository.deleteTicket("T-001") } returns Result.failure(TestData.httpException(403))

        viewModel.deleteTicket()

        assertFalse(viewModel.deleted.value)
        assertEquals(DetailMessage.FORBIDDEN, viewModel.message.value)
    }

    @Test fun failedDeleteShowsGenericError() = runTest {
        val viewModel = createViewModel()
        coEvery { repository.deleteTicket("T-001") } returns Result.failure(IOException("offline"))

        viewModel.deleteTicket()

        assertEquals(DetailMessage.ERROR, viewModel.message.value)
    }
}
