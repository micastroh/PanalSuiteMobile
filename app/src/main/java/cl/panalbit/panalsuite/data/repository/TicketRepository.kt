package cl.panalbit.panalsuite.data.repository

import androidx.room.withTransaction
import cl.panalbit.panalsuite.data.local.AppDatabase
import cl.panalbit.panalsuite.data.local.CommentEntity
import cl.panalbit.panalsuite.data.local.HistoryEntity
import cl.panalbit.panalsuite.data.local.PendingChangeEntity
import cl.panalbit.panalsuite.data.local.toDomain
import cl.panalbit.panalsuite.data.local.toEntity
import cl.panalbit.panalsuite.data.remote.TicketsApi
import cl.panalbit.panalsuite.data.remote.CommentRequest
import cl.panalbit.panalsuite.data.remote.CreateTicketRequest
import cl.panalbit.panalsuite.data.remote.TicketUpdate
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

enum class SaveResult { SYNCED, QUEUED }

/** Runs several database operations atomically. Abstracted so the repository can be unit tested. */
interface TransactionRunner {
    suspend fun inTransaction(block: suspend () -> Unit)
}

class RoomTransactionRunner(private val db: AppDatabase) : TransactionRunner {
    override suspend fun inTransaction(block: suspend () -> Unit) {
        db.withTransaction { block() }
    }
}

class TicketRepository(
    private val api: TicketsApi,
    db: AppDatabase,
    private val transactions: TransactionRunner = RoomTransactionRunner(db)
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
        syncPending()
        val remote = api.getTickets()
        transactions.inTransaction {
            if (pendingDao.getAll().isEmpty()) ticketDao.clear()
            ticketDao.upsertAll(remote.map { it.toEntity() })
        }
    }

    suspend fun refreshDetail(ticketId: String): Result<Unit> = safeCall {
        val comments = api.getComments(ticketId)
        val history = api.getHistory(ticketId)
        transactions.inTransaction {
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

    suspend fun deleteTicket(ticketId: String): Result<Unit> = safeCall {
        api.deleteTicket(ticketId)
        transactions.inTransaction {
            commentDao.deleteByTicket(ticketId)
            historyDao.deleteByTicket(ticketId)
            ticketDao.deleteById(ticketId)
        }
    }

    suspend fun changeStatus(ticket: Ticket, newStatus: Status, author: String): Result<SaveResult> =
        changeStatusRemote(ticket, newStatus, author).also { result ->
            if (result.getOrNull() == SaveResult.SYNCED) refreshDetail(ticket.id)
        }

    private suspend fun changeStatusRemote(ticket: Ticket, newStatus: Status, author: String): Result<SaveResult> =
        try {
            val updated = api.updateTicket(ticket.id, TicketUpdate(status = newStatus, updatedBy = author))
            ticketDao.upsert(updated.toEntity())
            Result.success(SaveResult.SYNCED)
        } catch (e: IOException) {
            queueStatusChange(ticket, newStatus, author)
            Result.success(SaveResult.QUEUED)
        } catch (e: HttpException) {
            Result.failure(e)
        }

    suspend fun addComment(ticketId: String, author: String, text: String): Result<SaveResult> =
        try {
            val created = api.addComment(ticketId, CommentRequest(author, text))
            commentDao.upsert(created.toEntity())
            Result.success(SaveResult.SYNCED)
        } catch (e: IOException) {
            queueComment(ticketId, author, text)
            Result.success(SaveResult.QUEUED)
        } catch (e: HttpException) {
            Result.failure(e)
        }

    suspend fun syncPending(): Int {
        var synced = 0
        for (change in pendingDao.getAll()) {
            try {
                if (change.newStatus != null) {
                    api.updateTicket(
                        change.ticketId,
                        TicketUpdate(status = Status.valueOf(change.newStatus), updatedBy = change.author)
                    )
                } else if (change.commentText != null) {
                    api.addComment(change.ticketId, CommentRequest(change.author, change.commentText))
                }
                pendingDao.delete(change.id)
                synced++
            } catch (e: HttpException) {
                pendingDao.delete(change.id)
            } catch (e: IOException) {
                break
            }
        }
        return synced
    }

    private suspend fun queueStatusChange(ticket: Ticket, newStatus: Status, author: String) {
        val timestamp = now()
        transactions.inTransaction {
            pendingDao.insert(
                PendingChangeEntity(
                    ticketId = ticket.id, newStatus = newStatus.name,
                    commentText = null, author = author, createdAt = timestamp
                )
            )
            ticketDao.upsert(ticket.copy(status = newStatus, updatedAt = timestamp).toEntity())
            historyDao.upsert(
                HistoryEntity(
                    id = "local-${System.currentTimeMillis()}", ticketId = ticket.id, author = author,
                    action = "Estado cambiado a $newStatus (pendiente de sincronizar)", createdAt = timestamp
                )
            )
        }
    }

    private suspend fun queueComment(ticketId: String, author: String, text: String) {
        val timestamp = now()
        transactions.inTransaction {
            pendingDao.insert(
                PendingChangeEntity(
                    ticketId = ticketId, newStatus = null,
                    commentText = text, author = author, createdAt = timestamp
                )
            )
            commentDao.upsert(
                CommentEntity(
                    id = "local-${System.currentTimeMillis()}", ticketId = ticketId,
                    author = author, text = text, createdAt = timestamp
                )
            )
        }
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