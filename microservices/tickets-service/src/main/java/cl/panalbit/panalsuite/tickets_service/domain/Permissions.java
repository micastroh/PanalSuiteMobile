package cl.panalbit.panalsuite.tickets_service.domain;

public final class Permissions {

    private Permissions() {
    }

    public static boolean canCreate(Role role) {
        return role == Role.REQUESTER || role == Role.ADMIN;
    }

    public static boolean canResolve(Role role) {
        return role == Role.RESOLVER || role == Role.SUPERVISOR;
    }

    public static boolean canAssign(Role role) {
        return role == Role.SUPERVISOR;
    }

    public static boolean canComment(Role role) {
        return role != Role.MANAGEMENT;
    }

    public static boolean canDelete(Role role) {
        return role == Role.ADMIN;
    }
}
