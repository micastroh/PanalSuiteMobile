package cl.panalbit.panalsuite.domain

enum class Role { REQUESTER, RESOLVER, SUPERVISOR, MANAGEMENT, ADMIN }
enum class Status { NEW, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED }
enum class Priority { LOW, MEDIUM, HIGH, CRITICAL }

data class User(
    val id: String,
    val name: String,
    val role: Role,
    val team: String
)

data class Ticket(
    val id: String,
    val flowType: String,
    val category: String,
    val priority: Priority,
    val status: Status,
    val createdAt: String,
    val updatedAt: String,
    val branch: String,
    val requesterId: String,
    val resolverTeam: String,
    val assigneeId: String?,
    val description: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val attachments: List<String> = emptyList()
)

data class Comment(
    val id: String,
    val ticketId: String,
    val author: String,
    val text: String,
    val createdAt: String
)

data class HistoryEntry(
    val id: String,
    val ticketId: String,
    val author: String,
    val action: String,
    val createdAt: String
)
