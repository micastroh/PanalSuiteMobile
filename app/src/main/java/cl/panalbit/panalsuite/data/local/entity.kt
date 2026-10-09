package cl.panalbit.panalsuite.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tickets")
data class TicketEntity(
    @PrimaryKey val id: String,
    val flowType: String,
    val category: String,
    val priority: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
    val branch: String,
    val requesterId: String,
    val resolverTeam: String,
    val assigneeId: String?,
    val description: String,
    val latitude: Double?,
    val longitude: Double?,
    val attachments: String
)

@Entity(tableName = "comments", indices = [Index("ticketId")])
data class CommentEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val author: String,
    val text: String,
    val createdAt: String
)

@Entity(tableName = "history", indices = [Index("ticketId")])
data class HistoryEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val author: String,
    val action: String,
    val createdAt: String
)

@Entity(tableName = "pending_changes")
data class PendingChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketId: String,
    val newStatus: String?,
    val commentText: String?,
    val author: String,
    val createdAt: String
)