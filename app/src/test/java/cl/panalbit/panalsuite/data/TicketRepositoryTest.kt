package cl.panalbit.panalsuite.data

import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.CommentDao
import cl.panalbit.panalsuite.data.local.HistoryDao
import cl.panalbit.panalsuite.data.local.PendingChangeDao
import cl.panalbit.panalsuite.data.local.PendingChangeEntity
import cl.panalbit.panalsuite.data.local.TicketDao
import cl.panalbit.panalsuite.data.local.toEntity
import cl.panalbit.panalsuite.data.remote.CommentRequest
import cl.panalbit.panalsuite.data.remote.CreateTicketRequest
import cl.panalbit.panalsuite.data.remote.TicketUpdate
import cl.panalbit.panalsuite.data.remote.TicketsApi
import cl.panalbit.panalsuite.data.repository.SaveResult
import cl.panalbit.panalsuite.data.repository.TicketRepository
import cl.panalbit.panalsuite.data.repository.TransactionRunner
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException

class TicketRepositoryTest {

    private val api = mockk<TicketsApi>()
    private val db = mockk<AppDatabase>()
    private val ticketDao = mockk<TicketDao>(relaxUnitFun = true)
    private val commentDao = mockk<CommentDao>(relaxUnitFun = true)
    private val historyDao = mockk<HistoryDao>(relaxUnitFun = true)
    private val pendingDao = mockk<PendingChangeDao>(relaxUnitFun = true)

    // Runs the block directly: no real Room database needed in a unit test
    private val transactions = object : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private val ticket = TestData.ticket("T-001", Status.NEW)

    private fun createRepository(): TicketRepository {
        every { db.ticketDao() } returns ticketDao
        every { db.commentDao() } returns commentDao
        every { db.historyDao() } returns historyDao
        every { db.pendingChangeDao() } returns pendingDao
        coEvery { pendingDao.getAll() } returns emptyList()
        coEvery { api.getComments(any()) } returns emptyList()
        coEvery { api.getHistory(any()) } returns emptyList()
        return TicketRepository(api, db, transactions)
    }

    private fun pendingStatus(id: Long = 1) = PendingChangeEntity(
        id = id, ticketId = "T-001", newStatus = "RESOLVED", commentText = null,
        author = "Marta", createdAt = "2026-10-02T10:00"
    )

    private fun pendingComment(id: Long = 2) = PendingChangeEntity(
        id = id, ticketId = "T-001", newStatus = null, commentText = "Revisando",
        author = "Marta", createdAt = "2026-10-02T10:05"
    )

    // ---------- observing local data ----------

    @Test fun observeTicketsMapsEntitiesToDomain() = runTest {
        every { ticketDao.observeAll() } returns flowOf(listOf(ticket.toEntity()))

        val result = createRepository().observeTickets().first()

        assertEquals(listOf(ticket), result)
    }

    @Test fun observeTicketReturnsNullWhenMissing() = runTest {
        every { ticketDao.observeById("T-404") } returns flowOf(null)

        assertEquals(null, createRepository().observeTicket("T-404").first())
    }

    @Test fun observeCommentsAndHistoryMapEntities() = runTest {
        val comment = Comment("c1", "T-001", "Marta", "Hola", "2026-10-02T10:00")
        every { commentDao.observeByTicket("T-001") } returns flowOf(listOf(comment.toEntity()))
        every { historyDao.observeByTicket("T-001") } returns flowOf(emptyList())
        every { pendingDao.observeCount() } returns flowOf(4)
        val repository = createRepository()

        assertEquals(listOf(comment), repository.observeComments("T-001").first())
        assertEquals(emptyList<Any>(), repository.observeHistory("T-001").first())
        assertEquals(4, repository.observePendingCount().first())
    }

    // ---------- refresh from the microservice ----------

    @Test fun refreshTicketsReplacesLocalDataWhenNothingIsPending() = runTest {
        coEvery { api.getTickets() } returns listOf(ticket)

        val result = createRepository().refreshTickets()

        assertTrue(result.isSuccess)
        coVerify { ticketDao.clear() }
        coVerify { ticketDao.upsertAll(listOf(ticket.toEntity())) }
    }

    @Test fun refreshTicketsKeepsLocalDataWhenChangesArePending() = runTest {
        val repository = createRepository()
        coEvery { pendingDao.getAll() } returns listOf(pendingStatus())
        coEvery { api.updateTicket(any(), any()) } throws IOException("offline")
        coEvery { api.getTickets() } returns listOf(ticket)

        repository.refreshTickets()

        coVerify(exactly = 0) { ticketDao.clear() }
        coVerify { ticketDao.upsertAll(any()) }
    }

    @Test fun refreshTicketsReturnsFailureWhenOffline() = runTest {
        coEvery { api.getTickets() } throws IOException("offline")

        assertTrue(createRepository().refreshTickets().exceptionOrNull() is IOException)
    }

    @Test fun refreshDetailStoresCommentsAndHistory() = runTest {
        val repository = createRepository()
        val comment = Comment("c1", "T-001", "Marta", "Hola", "2026-10-02T10:00")
        coEvery { api.getComments("T-001") } returns listOf(comment)

        val result = repository.refreshDetail("T-001")

        assertTrue(result.isSuccess)
        coVerify { commentDao.deleteByTicket("T-001") }
        coVerify { commentDao.upsertAll(listOf(comment.toEntity())) }
        coVerify { historyDao.deleteByTicket("T-001") }
    }

    // ---------- create / delete ----------

    @Test fun createTicketSavesTheCreatedTicketLocally() = runTest {
        val request = CreateTicketRequest("Mesa", "Falla", Priority.HIGH, "Centro", "u4", "Soporte TI", "Sin red")
        coEvery { api.createTicket(request) } returns ticket

        val result = createRepository().createTicket(request)

        assertEquals(ticket, result.getOrNull())
        coVerify { ticketDao.upsert(ticket.toEntity()) }
    }

    @Test fun createTicketReturnsFailureWhenForbidden() = runTest {
        coEvery { api.createTicket(any()) } throws TestData.httpException(403)
        val request = CreateTicketRequest("Mesa", "Falla", Priority.HIGH, "Centro", "u1", "Soporte TI", "Sin red")

        assertTrue(createRepository().createTicket(request).exceptionOrNull() is HttpException)
    }

    @Test fun deleteTicketRemovesLocalCopyAfterTheServerConfirms() = runTest {
        coEvery { api.deleteTicket("T-001") } returns Unit

        val result = createRepository().deleteTicket("T-001")

        assertTrue(result.isSuccess)
        coVerify { commentDao.deleteByTicket("T-001") }
        coVerify { historyDao.deleteByTicket("T-001") }
        coVerify { ticketDao.deleteById("T-001") }
    }

    @Test fun deleteTicketKeepsLocalCopyWhenTheServerRefuses() = runTest {
        coEvery { api.deleteTicket("T-001") } throws TestData.httpException(403)

        val result = createRepository().deleteTicket("T-001")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { ticketDao.deleteById(any()) }
    }

    // ---------- change status ----------

    @Test fun changeStatusIsSyncedWhenOnline() = runTest {
        val updated = ticket.copy(status = Status.RESOLVED)
        coEvery { api.updateTicket("T-001", TicketUpdate(status = Status.RESOLVED, updatedBy = "Marta")) } returns updated

        val result = createRepository().changeStatus(ticket, Status.RESOLVED, "Marta")

        assertEquals(SaveResult.SYNCED, result.getOrNull())
        coVerify { ticketDao.upsert(updated.toEntity()) }
        coVerify { api.getComments("T-001") }
    }

    @Test fun changeStatusIsQueuedWhenOffline() = runTest {
        coEvery { api.updateTicket(any(), any()) } throws IOException("offline")

        val result = createRepository().changeStatus(ticket, Status.IN_PROGRESS, "Marta")

        assertEquals(SaveResult.QUEUED, result.getOrNull())
        coVerify { pendingDao.insert(any()) }
        coVerify { ticketDao.upsert(any()) }
        coVerify { historyDao.upsert(any()) }
    }

    @Test fun changeStatusReturnsFailureWhenTheServerRefuses() = runTest {
        coEvery { api.updateTicket(any(), any()) } throws TestData.httpException(403)

        val result = createRepository().changeStatus(ticket, Status.CLOSED, "Pedro")

        assertTrue(result.exceptionOrNull() is HttpException)
        coVerify(exactly = 0) { pendingDao.insert(any()) }
    }

    // ---------- comments ----------

    @Test fun addCommentIsSyncedWhenOnline() = runTest {
        val created = Comment("c9", "T-001", "Marta", "Listo", "2026-10-02T11:00")
        coEvery { api.addComment("T-001", CommentRequest("Marta", "Listo")) } returns created

        val result = createRepository().addComment("T-001", "Marta", "Listo")

        assertEquals(SaveResult.SYNCED, result.getOrNull())
        coVerify { commentDao.upsert(created.toEntity()) }
    }

    @Test fun addCommentIsQueuedWhenOffline() = runTest {
        coEvery { api.addComment(any(), any()) } throws IOException("offline")

        val result = createRepository().addComment("T-001", "Marta", "Listo")

        assertEquals(SaveResult.QUEUED, result.getOrNull())
        coVerify { pendingDao.insert(any()) }
        coVerify { commentDao.upsert(any()) }
    }

    @Test fun addCommentReturnsFailureWhenForbidden() = runTest {
        coEvery { api.addComment(any(), any()) } throws TestData.httpException(403)

        assertTrue(createRepository().addComment("T-001", "Gerencia", "Hola").isFailure)
    }

    // ---------- offline queue ----------

    @Test fun syncPendingSendsEverythingAndCountsIt() = runTest {
        val repository = createRepository()
        coEvery { pendingDao.getAll() } returns listOf(pendingStatus(1), pendingComment(2))
        coEvery { api.updateTicket(any(), any()) } returns ticket
        coEvery { api.addComment(any(), any()) } returns Comment("c1", "T-001", "Marta", "Revisando", "2026-10-02T10:05")

        val synced = repository.syncPending()

        assertEquals(2, synced)
        coVerify { pendingDao.delete(1) }
        coVerify { pendingDao.delete(2) }
    }

    @Test fun syncPendingDropsChangesTheServerRejects() = runTest {
        val repository = createRepository()
        coEvery { pendingDao.getAll() } returns listOf(pendingStatus(1))
        coEvery { api.updateTicket(any(), any()) } throws TestData.httpException(403)

        val synced = repository.syncPending()

        assertEquals(0, synced)
        coVerify { pendingDao.delete(1) }
    }

    @Test fun syncPendingStopsWhenThereIsNoConnection() = runTest {
        val repository = createRepository()
        coEvery { pendingDao.getAll() } returns listOf(pendingStatus(1), pendingComment(2))
        coEvery { api.updateTicket(any(), any()) } throws IOException("offline")

        val synced = repository.syncPending()

        assertEquals(0, synced)
        coVerify(exactly = 0) { pendingDao.delete(any()) }
    }
}
