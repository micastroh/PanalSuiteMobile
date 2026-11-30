package cl.panalbit.panalsuite.domain

object Permissions {
    fun canCreate(role: Role) = role == Role.REQUESTER || role == Role.ADMIN
    fun canResolve(role: Role) = role == Role.RESOLVER || role == Role.SUPERVISOR
    fun canAssign(role: Role) = role == Role.SUPERVISOR
    fun canComment(role: Role) = role != Role.MANAGEMENT
    fun canSeeSummary(role: Role) =
        role == Role.SUPERVISOR || role == Role.MANAGEMENT || role == Role.ADMIN
    fun canManageUsers(role: Role) = role == Role.ADMIN
    fun canDelete(role: Role) = role == Role.ADMIN
}
