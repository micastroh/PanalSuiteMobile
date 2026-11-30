package cl.panalbit.panalsuite.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.panalbit.panalsuite.domain.Comment
import cl.panalbit.panalsuite.domain.HistoryEntry
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.domain.Ticket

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

fun Ticket.toEntity() = TicketEntity(
    id, flowType, category, priority.name, status.name, createdAt, updatedAt,
    branch, requesterId, resolverTeam, assigneeId, description,
    latitude, longitude, (attachments as List<String>?).orEmpty().joinToString(",")
)

fun TicketEntity.toDomain() = Ticket(
    id, flowType, category, Priority.valueOf(priority), Status.valueOf(status),
    createdAt, updatedAt, branch, requesterId, resolverTeam, assigneeId, description,
    latitude, longitude, attachments.split(",").filter { it.isNotBlank() }
)

fun Comment.toEntity() = CommentEntity(id, ticketId, author, text, createdAt)
fun CommentEntity.toDomain() = Comment(id, ticketId, author, text, createdAt)

fun HistoryEntry.toEntity() = HistoryEntity(id, ticketId, author, action, createdAt)
fun HistoryEntity.toDomain() = HistoryEntry(id, ticketId, author, action, createdAt)