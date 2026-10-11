package cl.panalbit.panalsuite.data.repository

import androidx.room.withTransaction
import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.toDomain
import cl.panalbit.panalsuite.data.local.toEntity
import cl.panalbit.panalsuite.data.remote.ApiService
import cl.panalbit.panalsuite.data.remote.CreateTicketRequest
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Ticket
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

enum class SaveResult { SYNCED, QUEUED }

class TicketRepository(
    private val api: ApiService,
    private val db: AppDatabase
) {
    private val ticketDao = db.ticketDao()
    private val commentDao = db.commentDao()
    private val historyDao = db.historyDao()
    private val pendingDao = db.pendingChangeDao()

    fun observeTickets(): Flow<List<Ticket>> =
        ticketDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeTicket(id: String): Flow<Ticket?> =
        ticketDao.observeById(id).map { it?.toDomain() }

    fun observeComments(ticketId: String): Flow<List<Comment>> =
        commentDao.observeByTicket(ticketId).map { list -> list.map { it.toDomain() } }

    fun observeHistory(ticketId: String): Flow<List<HistoryEntry>> =
        historyDao.observeByTicket(ticketId).map { list -> list.map { it.toDomain() } }

    fun observePendingCount(): Flow<Int> = pendingDao.observeCount()

    suspend fun refreshTickets(): Result<Unit> = safeCall {
        val remote = api.getTickets()
        db.withTransaction {
            ticketDao.clear()
            ticketDao.upsertAll(remote.map { it.toEntity() })
        }
    }

    suspend fun refreshDetail(ticketId: String): Result<Unit> = safeCall {
        val comments = api.getComments(ticketId)
        val history = api.getHistory(ticketId)
        db.withTransaction {
            commentDao.deleteByTicket(ticketId)
            commentDao.upsertAll(comments.map { it.toEntity() })
            historyDao.deleteByTicket(ticketId)
            historyDao.upsertAll(history.map { it.toEntity() })
        }
    }

    suspend fun createTicket(request: CreateTicketRequest): Result<Ticket> = safeCall {
        val created = api.createTicket(request)
        ticketDao.upsert(created.toEntity())
        created
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: HttpException) {
        Result.failure(e)
    }

    private fun now() = LocalDateTime.now().toString().take(16)
}