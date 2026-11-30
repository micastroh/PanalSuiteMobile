package cl.panalbit.panalsuite.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TicketDao {
    @Query("SELECT * FROM tickets ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets WHERE id = :id")
    fun observeById(id: String): Flow<TicketEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TicketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TicketEntity)

    @Query("DELETE FROM tickets")
    suspend fun clear()

    @Query("DELETE FROM tickets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM comments WHERE ticketId = :ticketId ORDER BY createdAt ASC")
    fun observeByTicket(ticketId: String): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CommentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CommentEntity)

    @Query("DELETE FROM comments WHERE ticketId = :ticketId")
    suspend fun deleteByTicket(ticketId: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history WHERE ticketId = :ticketId ORDER BY createdAt DESC")
    fun observeByTicket(ticketId: String): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HistoryEntity)

    @Query("DELETE FROM history WHERE ticketId = :ticketId")
    suspend fun deleteByTicket(ticketId: String)
}

@Dao
interface PendingChangeDao {
    @Query("SELECT * FROM pending_changes ORDER BY id ASC")
    suspend fun getAll(): List<PendingChangeEntity>

    @Query("SELECT COUNT(*) FROM pending_changes")
    fun observeCount(): Flow<Int>

    @Insert
    suspend fun insert(item: PendingChangeEntity)

    @Query("DELETE FROM pending_changes WHERE id = :id")
    suspend fun delete(id: Long)
}